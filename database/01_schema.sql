-- =============================================================================
-- SABORES DEL PACIFICO - SCRIPT 01: CREACION DE ESQUEMA Y TABLAS RELACIONALES
-- Motor objetivo: MariaDB 10.6+ / 11.4+ / 13.x
-- Orden de ejecucion: 1 de 2 (ejecutar antes de 02_seed_data.sql)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS sabores_pacifico_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sabores_pacifico_db;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS historial_estados_pedido;
DROP TABLE IF EXISTS pagos;
DROP TABLE IF EXISTS detalles_pedido;
DROP TABLE IF EXISTS pedidos;
DROP TABLE IF EXISTS reservas;
DROP TABLE IF EXISTS mesas;
DROP TABLE IF EXISTS platos;
DROP TABLE IF EXISTS categorias;
DROP TABLE IF EXISTS clientes;
DROP TABLE IF EXISTS usuarios;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Tabla de usuarios del sistema (autenticacion y autorizacion RBAC)
CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL,
    rol VARCHAR(30) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion DATETIME(6) NOT NULL,
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_username UNIQUE (username),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT chk_usuarios_rol CHECK (rol IN ('ADMIN', 'MESERO', 'COCINA', 'DOMICILIARIO', 'CLIENTE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Tabla de clientes (vinculables opcionalmente a una cuenta de usuario web)
CREATE TABLE clientes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NULL,
    documento VARCHAR(30) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    telefono VARCHAR(30) NOT NULL,
    email VARCHAR(120) NOT NULL,
    direccion VARCHAR(200) NULL,
    referencia_direccion VARCHAR(200) NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_registro DATETIME(6) NOT NULL,
    CONSTRAINT pk_clientes PRIMARY KEY (id),
    CONSTRAINT uk_clientes_usuario UNIQUE (usuario_id),
    CONSTRAINT uk_clientes_documento UNIQUE (documento),
    CONSTRAINT uk_clientes_email UNIQUE (email),
    CONSTRAINT fk_clientes_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Tabla de categorias del menu
CREATE TABLE categorias (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(255) NULL,
    orden_visual INT NOT NULL DEFAULT 1,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_categorias PRIMARY KEY (id),
    CONSTRAINT uk_categorias_nombre UNIQUE (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Tabla de platos / productos del menu con inventario basico
CREATE TABLE platos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    categoria_id BIGINT NOT NULL,
    codigo VARCHAR(25) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(350) NULL,
    precio DECIMAL(12,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL DEFAULT 5,
    tiempo_preparacion_min INT NOT NULL DEFAULT 15,
    disponible BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_platos PRIMARY KEY (id),
    CONSTRAINT uk_platos_codigo UNIQUE (codigo),
    CONSTRAINT uk_platos_nombre UNIQUE (nombre),
    CONSTRAINT fk_platos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_platos_precio CHECK (precio > 0),
    CONSTRAINT chk_platos_stock CHECK (stock >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Tabla de mesas del restaurante
CREATE TABLE mesas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(20) NOT NULL,
    capacidad INT NOT NULL,
    ubicacion VARCHAR(80) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_mesas PRIMARY KEY (id),
    CONSTRAINT uk_mesas_codigo UNIQUE (codigo),
    CONSTRAINT chk_mesas_capacidad CHECK (capacidad >= 1),
    CONSTRAINT chk_mesas_estado CHECK (estado IN ('DISPONIBLE', 'RESERVADA', 'OCUPADA', 'MANTENIMIENTO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Tabla de reservas de mesas
CREATE TABLE reservas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo_reserva VARCHAR(30) NOT NULL,
    cliente_id BIGINT NOT NULL,
    mesa_id BIGINT NOT NULL,
    registrado_por_id BIGINT NOT NULL,
    fecha_reserva DATE NOT NULL,
    hora_reserva TIME(6) NOT NULL,
    numero_personas INT NOT NULL,
    estado VARCHAR(30) NOT NULL,
    observaciones VARCHAR(300) NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    CONSTRAINT pk_reservas PRIMARY KEY (id),
    CONSTRAINT uk_reservas_codigo UNIQUE (codigo_reserva),
    CONSTRAINT fk_reservas_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_reservas_mesa FOREIGN KEY (mesa_id) REFERENCES mesas (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_reservas_registrado_por FOREIGN KEY (registrado_por_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_reservas_personas CHECK (numero_personas >= 1),
    CONSTRAINT chk_reservas_estado CHECK (estado IN ('PENDIENTE', 'CONFIRMADA', 'CUMPLIDA', 'CANCELADA'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_reservas_fecha_estado ON reservas (fecha_reserva, estado);

-- 7. Tabla principal de pedidos (en mesa y a domicilio)
CREATE TABLE pedidos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero_pedido VARCHAR(30) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    cliente_id BIGINT NULL,
    mesa_id BIGINT NULL,
    reserva_id BIGINT NULL,
    mesero_id BIGINT NULL,
    domiciliario_id BIGINT NULL,
    direccion_entrega VARCHAR(220) NULL,
    telefono_contacto VARCHAR(30) NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    costo_domicilio DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(12,2) NOT NULL,
    observaciones VARCHAR(350) NULL,
    motivo_cancelacion VARCHAR(250) NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    fecha_actualizacion DATETIME(6) NOT NULL,
    fecha_cierre DATETIME(6) NULL,
    CONSTRAINT pk_pedidos PRIMARY KEY (id),
    CONSTRAINT uk_pedidos_numero UNIQUE (numero_pedido),
    CONSTRAINT uk_pedidos_reserva UNIQUE (reserva_id),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pedidos_mesa FOREIGN KEY (mesa_id) REFERENCES mesas (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pedidos_reserva FOREIGN KEY (reserva_id) REFERENCES reservas (id)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_pedidos_mesero FOREIGN KEY (mesero_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pedidos_domiciliario FOREIGN KEY (domiciliario_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_pedidos_tipo CHECK (tipo IN ('MESA', 'DOMICILIO')),
    CONSTRAINT chk_pedidos_estado CHECK (estado IN ('RECIBIDO', 'EN_PREPARACION', 'LISTO', 'ENTREGADO', 'PAGADO', 'CANCELADO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_pedidos_estado_tipo ON pedidos (estado, tipo);
CREATE INDEX idx_pedidos_fecha_creacion ON pedidos (fecha_creacion);

-- 8. Tabla de detalles / lineas de pedido
CREATE TABLE detalles_pedido (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    plato_id BIGINT NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    notas VARCHAR(200) NULL,
    CONSTRAINT pk_detalles_pedido PRIMARY KEY (id),
    CONSTRAINT fk_detalles_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_detalles_plato FOREIGN KEY (plato_id) REFERENCES platos (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_detalles_cantidad CHECK (cantidad >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Tabla de pagos y cierre de cuenta
CREATE TABLE pagos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    registrado_por_id BIGINT NOT NULL,
    metodo_pago VARCHAR(30) NOT NULL,
    monto_total DECIMAL(12,2) NOT NULL,
    monto_recibido DECIMAL(12,2) NOT NULL,
    cambio DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    referencia_transaccion VARCHAR(60) NOT NULL,
    fecha_pago DATETIME(6) NOT NULL,
    observaciones VARCHAR(250) NULL,
    CONSTRAINT pk_pagos PRIMARY KEY (id),
    CONSTRAINT uk_pagos_pedido UNIQUE (pedido_id),
    CONSTRAINT uk_pagos_referencia UNIQUE (referencia_transaccion),
    CONSTRAINT fk_pagos_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pagos_registrado_por FOREIGN KEY (registrado_por_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_pagos_metodo CHECK (metodo_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_pagos_fecha ON pagos (fecha_pago);

-- 10. Tabla de auditoria e historial de estados del pedido
CREATE TABLE historial_estados_pedido (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    estado_anterior VARCHAR(30) NULL,
    estado_nuevo VARCHAR(30) NOT NULL,
    usuario_id BIGINT NULL,
    comentario VARCHAR(250) NULL,
    fecha_cambio DATETIME(6) NOT NULL,
    CONSTRAINT pk_historial_pedido PRIMARY KEY (id),
    CONSTRAINT fk_historial_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_historial_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
