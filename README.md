# Sabores del Pacífico — Plataforma de Gestión Gastronómica

![Java 17](https://img.shields.io/badge/Java-17-0f4c5c?logo=openjdk)
![Spring Boot 3.4](https://img.shields.io/badge/Spring%20Boot-3.4.5-6db33f?logo=springboot)
![Spring Security 6](https://img.shields.io/badge/Spring%20Security-6.4-6db33f?logo=springsecurity)
![MariaDB 11.4](https://img.shields.io/badge/MariaDB-11.4-003545?logo=mariadb)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ed?logo=docker)

Sistema web integral desarrollado con **Spring Boot 3.4**, **Thymeleaf**, **Spring Data JPA**, **Spring Security 6** y **MariaDB** para gestionar de punta a punta la operación de un restaurante: landing pública y carta en vivo, control de inventario, reservas con validación de aforo y cruces horarios, comandas en salón y domicilios, tablero operativo de cocina (**KDS**), facturación con comprobantes imprimibles y reportes gerenciales exportables a **CSV**.

---

## Características Principales

- **Portal Público y Carta Interactiva (`/`, `/menu`):** Landing page conectada en tiempo real con las categorías activas y especialidades con existencias disponibles, filtros combinados y auto-registro de clientes (`/registro`).
- **Reservas Inteligentes (`/reservas`):** Validación automática de capacidad de mesa, horario operativo (`11:00` a `22:00`), bloqueo de ventanas solapadas (±2 horas) y apertura directa de pedido en mesa a partir de una reserva confirmada.
- **Pedidos Omnicanal e Inventario Transaccional (`/pedidos`, `/domicilios`):** Atención en salón y despachos a domicilio con descuento inmediato de stock, reversión automática ante cancelaciones, asignación de repartidores y auditoría completa del historial de estados.
- **Tablero de Cocina — KDS (`/cocina`):** Vista operativa en columnas (`RECIBIDO` → `EN_PREPARACION` → `LISTO`) ordenada por prioridad de llegada para el equipo de fogones.
- **Caja, Pagos y Comprobantes Imprimibles (`/pagos`):** Liquidación verificada en servidor (`Efectivo`, `Tarjeta Débito / Crédito`, `Transferencia / Nequi / PSE`), cálculo exacto de cambio, liberación automática de mesa y comprobante optimizado para impresión o PDF (`@media print`).
- **Reportes Consolidados y Exportación CSV (`/reportes`):** Indicadores por rango de fechas, desglose Salón vs. Domicilio, recaudo por medio de pago, ranking de platos más vendidos y descarga directa en CSV compatible con Excel/Sheets.
- **Seguridad Basada en Roles (RBAC):** Autenticación con hash `BCrypt`, protección `CSRF` en todas las operaciones de escritura, control en rutas y métodos (`@PreAuthorize`) y aislamiento de titularidad para **5 roles** (`ADMIN`, `MESERO`, `COCINA`, `DOMICILIARIO`, `CLIENTE`).

---

## Stack Tecnológico

| Capa | Tecnología | Detalle |
| :--- | :--- | :--- |
| **Lenguaje y Runtime** | Java 17 | OpenJDK / Eclipse Temurin 17 |
| **Framework Backend** | Spring Boot `3.4.5` | Spring Web MVC, Validación (`Jakarta Bean Validation`) |
| **Persistencia** | Spring Data JPA / Hibernate `6.6` | `ddl-auto=validate`, `open-in-view=false`, consultas `JOIN FETCH` |
| **Base de Datos** | MariaDB `11.4 LTS` | Esquema relacional normalizado de 10 tablas (`InnoDB`, `utf8mb4`) |
| **Seguridad** | Spring Security `6.4` | `BCryptPasswordEncoder`, `CSRF`, RBAC de 5 roles |
| **Frontend SSR** | Thymeleaf `3.1` + Bootstrap `5.3.3` | Diseño responsivo, Bootstrap Icons y hojas `@media print` vía WebJars |
| **Contenedores y Testing** | Docker Compose + JUnit 5 / MockMvc | Despliegue reproducible en 1 comando y 12 pruebas de integración E2E |

Para consultar los diagramas de arquitectura en capas, modelo entidad-relación y máquina de estados, revisa **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**.

---

## Inicio Rápido

### Opción 1: Levantar todo con Docker Compose (Recomendado)

No requiere tener Java, Maven ni MariaDB instalados localmente. Desde la raíz del repositorio:

```bash
docker compose up --build -d
```

Esto construye la aplicación en múltiples etapas, levanta **MariaDB 11.4**, inicializa automáticamente el esquema (`database/01_schema.sql`) junto con los datos de demostración (`database/02_seed_data.sql`) y publica el sistema en:

- **Aplicación web:** `http://localhost:8080`

Para detener los contenedores:

```bash
docker compose down
```

### Opción 2: Ejecución Local (JDK 17 + Maven Wrapper)

1. **Base de datos:** Puedes levantar únicamente el contenedor de MariaDB en el puerto `3307`:
   ```bash
   docker compose up -d mariadb
   DB_PORT=3307 ./mvnw spring-boot:run
   ```
   O usar una instancia local de MariaDB en `localhost:3306` cargando los scripts en orden:
   ```bash
   mariadb -u root -p -e "CREATE DATABASE IF NOT EXISTS sabores_pacifico_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; CREATE USER IF NOT EXISTS 'sabores_user'@'localhost' IDENTIFIED BY 'sabores_demo_2026'; GRANT ALL PRIVILEGES ON sabores_pacifico_db.* TO 'sabores_user'@'localhost'; FLUSH PRIVILEGES;"
   mariadb -u sabores_user -psabores_demo_2026 < database/01_schema.sql
   mariadb -u sabores_user -psabores_demo_2026 < database/02_seed_data.sql
   ./mvnw spring-boot:run
   ```
2. Abre `http://localhost:8080` en el navegador.

---

## Variables de Entorno

Puedes personalizar la configuración copiando `.env.example` como `.env` o exportando las siguientes variables:

| Variable | Valor por defecto | Descripción |
| :--- | :--- | :--- |
| `DB_HOST` | `localhost` (`mariadb` en Docker) | Host del servidor MariaDB |
| `DB_PORT` | `3306` | Puerto TCP de MariaDB |
| `DB_NAME` | `sabores_pacifico_db` | Nombre de la base de datos |
| `DB_USER` | `sabores_user` | Usuario de conexión |
| `DB_PASSWORD` | `sabores_demo_2026` | Contraseña de conexión |
| `SERVER_PORT` | `8080` | Puerto HTTP de la aplicación |
| `COSTO_DOMICILIO_BASE` | `5000.00` | Tarifa base de envío en COP para pedidos a domicilio |

---

## Accesos de Demostración por Rol

En la pantalla de inicio de sesión (`/login`) dispones de botones de **autocompletado rápido** para probar cada perfil operativo:

| Rol | Usuario | Contraseña | Capacidades Principales |
| :--- | :--- | :--- | :--- |
| **Administrador** | `admin` | `Admin123*` | Gestión total de catálogos, usuarios, inventario, operación, pagos y reportes CSV. |
| **Mesero** | `mesero1` | `Mesero123*` | Reservas, apertura y atención de pedidos en salón/domicilio, asignación de repartidor y caja. |
| **Cocina** | `cocina1` | `Cocina123*` | Tablero KDS (`/cocina`) y avance de preparación (`RECIBIDO` → `EN_PREPARACION` → `LISTO`). |
| **Domiciliario** | `domicilio1` | `Domicilio123*` | Gestión de entregas asignadas (`/domicilios`) y recaudo contraentrega. |
| **Cliente** | `cliente1` | `Cliente123*` | Reservas propias, pedidos a domicilio, perfil y descarga de comprobantes. |

---

## Pruebas Automatizadas

El proyecto cuenta con una suite de **12 pruebas de integración de extremo a extremo** (`SaboresPacificoIntegrationTest`) que verifican autenticación, RBAC, protección CSRF, validaciones de negocio, flujos completos en mesa y domicilio, reversión transaccional de stock, landing pública y exportación CSV:

```bash
./mvnw clean test
```

---

## Estructura del Repositorio

```text
sabores-del-pacifico/
├── database/
│   ├── 01_schema.sql                # Esquema relacional (10 tablas, claves foráneas y restricciones CHECK)
│   └── 02_seed_data.sql             # Datos iniciales de demostración (usuarios BCrypt, menú y pedidos)
├── docs/
│   └── ARCHITECTURE.md              # Arquitectura en capas, diagramas Mermaid y matriz RBAC
├── src/
│   ├── main/java/com/samuelcuero/saborespacifico/
│   │   ├── config/                  # Spring Security, UserDetailsService y configuración RBAC
│   │   ├── controller/              # Controladores MVC, landing, pagos y exportación CSV
│   │   ├── dto/                     # DTOs de entrada validados y proyecciones de reportes
│   │   ├── exception/               # Excepciones de negocio y recursos no encontrados
│   │   ├── mapper/                  # Conversión desacoplada DTO <-> Entidad
│   │   ├── model/                   # Entidades JPA y enumeraciones de dominio
│   │   ├── repository/              # Repositorios Spring Data JPA y consultas JPQL optimizadas
│   │   └── service/                 # Lógica de negocio transaccional
│   ├── main/resources/
│   │   ├── static/css/styles.css    # Estilos visuales y reglas de impresión (@media print)
│   │   ├── templates/               # Vistas Thymeleaf modulares por dominio
│   │   └── application.properties   # Configuración parametrizada por variables de entorno
│   └── test/                        # Suite de integración SaboresPacificoIntegrationTest
├── Dockerfile                       # Construcción multi-etapa (JDK 17 -> JRE 17 Alpine sin privilegios)
├── docker-compose.yml               # Orquestación completa App + MariaDB con healthcheck
└── pom.xml                          # Descriptor Maven y dependencias
```
