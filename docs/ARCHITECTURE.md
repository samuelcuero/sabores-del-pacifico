# Arquitectura del Sistema — Sabores del Pacífico

Este documento resume el diseño técnico, el modelo de datos relacional, la máquina de estados transaccional y el esquema de seguridad de **Sabores del Pacífico**.

---

## 1. Arquitectura Multicapa

La aplicación sigue una arquitectura en capas estricta bajo el paquete base `com.samuelcuero.saborespacifico`. Las vistas nunca acceden directamente a repositorios y las entidades JPA no se exponen sin control en formularios de escritura.

```mermaid
flowchart LR
    subgraph Cliente["Navegador Web"]
        UI["Thymeleaf + Bootstrap 5 + CSS Print"]
    end

    subgraph Seguridad["Seguridad (config)"]
        SEC["SecurityFilterChain + CSRF + @PreAuthorize"]
        UDS["CustomUserDetailsService (BCrypt)"]
    end

    subgraph Presentacion["Presentación (controller + dto + mapper)"]
        CTRL["Controladores MVC + Exportación CSV"]
        DTO["FormDTO (@Valid) / DTOs de Reporte"]
        MAP["Mappers DTO <-> Entidad"]
    end

    subgraph Negocio["Dominio y Servicios (service + exception)"]
        SRV["Servicios @Transactional"]
        EX["ReglaNegocioException / RecursoNoEncontradoException"]
    end

    subgraph Persistencia["Persistencia (repository + model)"]
        REP["Repositorios Spring Data JPA (JOIN FETCH)"]
        DB[("MariaDB 11.4\n10 Tablas InnoDB")]
    end

    UI <--> SEC --> CTRL
    SEC --> UDS --> REP
    CTRL <--> DTO
    CTRL --> MAP
    CTRL --> SRV
    SRV --> EX
    SRV --> REP <--> DB
```

### Decisiones Técnicas Clave
- **Validación estricta de esquema (`ddl-auto=validate`):** Hibernate verifica al iniciar que las 10 entidades JPA coincidan exactamente con las columnas, tipos y restricciones definidas en `database/01_schema.sql`.
- **Sin consultas perezosas en vistas (`open-in-view=false`):** Todas las relaciones requeridas por las plantillas Thymeleaf se resuelven explícitamente en la capa de repositorio mediante `JOIN FETCH` o `@EntityGraph`, evitando problemas `N+1` y `LazyInitializationException`.
- **Integridad monetaria en servidor:** Los precios unitarios, subtotales, recargo de domicilio, total a pagar y cambio devuelto se recalculan siempre en el servidor dentro de transacciones `@Transactional`.

---

## 2. Modelo Entidad-Relación (10 Tablas)

```mermaid
erDiagram
    USUARIOS ||--o| CLIENTES : "vincula cuenta opcional"
    USUARIOS ||--o{ RESERVAS : "registra"
    USUARIOS ||--o{ PEDIDOS : "atiende o reparte"
    USUARIOS ||--o{ PAGOS : "recauda"
    USUARIOS ||--o{ HISTORIAL_ESTADOS_PEDIDO : "audita"

    CLIENTES ||--o{ RESERVAS : "solicita"
    CLIENTES ||--o{ PEDIDOS : "titular"

    MESAS ||--o{ RESERVAS : "asigna"
    MESAS ||--o{ PEDIDOS : "ocupa"

    CATEGORIAS ||--o{ PLATOS : "clasifica"
    RESERVAS ||--o| PEDIDOS : "origina"

    PEDIDOS ||--|{ DETALLES_PEDIDO : "contiene"
    PLATOS ||--o{ DETALLES_PEDIDO : "referencia"
    PEDIDOS ||--o| PAGOS : "liquida"
    PEDIDOS ||--|{ HISTORIAL_ESTADOS_PEDIDO : "traza"
```

- **Baja lógica y eliminación condicionada:** Si una categoría, plato, mesa o cliente posee registros históricos asociados (pedidos o reservas), el sistema aplica baja lógica (`activa = false` / `disponible = false`) en lugar de eliminar físicamente la fila, preservando la integridad contable.

---

## 3. Máquina de Estados del Pedido

Todo cambio de estado es validado por `EstadoPedido` y `PedidoService`, dejando registro de usuario, fecha/hora y comentario en `historial_estados_pedido`:

```mermaid
stateDiagram-v2
    [*] --> RECIBIDO : Apertura (descuenta stock y ocupa mesa)
    RECIBIDO --> EN_PREPARACION : Cocina inicia fogones
    EN_PREPARACION --> LISTO : Cocina termina platos
    LISTO --> ENTREGADO : Mesero sirve o Domiciliario entrega
    ENTREGADO --> PAGADO : Registro de pago (libera mesa)

    RECIBIDO --> CANCELADO : Cancelación (revierte stock y libera mesa)
    EN_PREPARACION --> CANCELADO : Cancelación autorizada (revierte stock y libera mesa)

    PAGADO --> [*]
    CANCELADO --> [*]
```

---

## 4. Matriz de Control de Acceso (RBAC)

La autorización se aplica en tres niveles: filtros HTTP en `SecurityConfig`, anotaciones `@PreAuthorize` en controladores y validación de propiedad del recurso en servicios.

| Módulo | Público | `CLIENTE` | `DOMICILIARIO` | `COCINA` | `MESERO` | `ADMIN` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Landing (`/`) y Carta (`/menu`) | Lectura | Lectura | Lectura | Lectura | Lectura | Lectura |
| Auto-registro (`/registro`) | Sí | — | — | — | — | — |
| Reservas (`/reservas`) | — | Propias | — | — | Gestión | Total |
| Pedidos Salón (`/pedidos`) | — | — | — | Consulta | Gestión | Total |
| Domicilios (`/domicilios`) | — | Crear/Ver propios | Asignados | Consulta | Crear/Asignar | Total |
| Tablero KDS (`/cocina`) | — | — | — | Operación | Lectura | Total |
| Pagos y Comprobantes (`/pagos`) | — | Recibos propios | Cobro asignado | — | Registrar/Ver | Total |
| Catálogos (`/platos`, `/mesas`, `/categorias`) | — | — | — | Consulta platos | Consulta/Estado | CRUD + Stock |
| Usuarios (`/usuarios`) y Reportes (`/reportes`) | — | — | — | — | — | Exclusivo + CSV |
