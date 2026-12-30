-- =============================================================================
-- SABORES DEL PACIFICO - SCRIPT 02: CARGA DE DATOS INICIALES DE DEMOSTRACION
-- Orden de ejecucion: 2 de 2 (ejecutar despues de 01_schema.sql)
-- Cuentas de demostracion por rol (almacenadas con hash BCrypt):
--   admin      -> Admin123*      (Rol: ADMIN)
--   mesero1    -> Mesero123*     (Rol: MESERO)
--   cocina1    -> Cocina123*     (Rol: COCINA)
--   domicilio1 -> Domicilio123*  (Rol: DOMICILIARIO)
--   cliente1   -> Cliente123*    (Rol: CLIENTE)
--   cliente2   -> Cliente123*    (Rol: CLIENTE)
--   inactivo1  -> Mesero123*     (Cuenta deshabilitada para validacion de estado)
-- =============================================================================

USE sabores_pacifico_db;

-- 1. Usuarios de demostracion por rol
INSERT INTO usuarios (id, username, password_hash, nombre_completo, email, rol, activo, fecha_creacion) VALUES
(1, 'admin',      '$2a$10$KrI4Zw5.YmXo/ViEK49gl.ocq.Rhpm5uDvq/5Pk3XyaMDrt3ZjMG6', 'Luz Marina Valencia',       'admin@saborespacifico.com',      'ADMIN',        TRUE,  NOW()),
(2, 'mesero1',    '$2a$10$uWziXRrzo/y0NojwW62qgeyTE2oByRyPY2OnJ2yGnkz.Co5bxLq/i', 'Jhon Jairo Mosquera',       'mesero1@saborespacifico.com',    'MESERO',       TRUE,  NOW()),
(3, 'cocina1',    '$2a$10$46AxrAmdTX8x1zdFQrjQE.ZvpGHH2E/.DQjdsOMoftyL5XjDL0DaW', 'Chef Zully Rentería',       'cocina1@saborespacifico.com',    'COCINA',       TRUE,  NOW()),
(4, 'domicilio1', '$2a$10$BQ54MVZp9JG4C1NZ2lqwX./95emhi2r5e8qiHx9n1u091RCg87kHG', 'Brayan Sinisterra',         'domicilio1@saborespacifico.com', 'DOMICILIARIO', TRUE,  NOW()),
(5, 'cliente1',   '$2a$10$FZLIjXN/vCod0eJuXIpWuem/aR7sb0uQyX3c1wz3HGOwB/RmL6aDS', 'Camila Andrea Hinestroza',  'camila.hinestroza@ejemplo.com',  'CLIENTE',      TRUE,  NOW()),
(6, 'cliente2',   '$2a$10$FZLIjXN/vCod0eJuXIpWuem/aR7sb0uQyX3c1wz3HGOwB/RmL6aDS', 'Andrés Felipe Angulo',      'andres.angulo@ejemplo.com',      'CLIENTE',      TRUE,  NOW()),
(7, 'inactivo1',  '$2a$10$uWziXRrzo/y0NojwW62qgeyTE2oByRyPY2OnJ2yGnkz.Co5bxLq/i', 'Operador Inactivo',         'inactivo@saborespacifico.com',   'MESERO',       FALSE, NOW());

-- 2. Clientes registrados
INSERT INTO clientes (id, usuario_id, documento, nombre_completo, telefono, email, direccion, referencia_direccion, activo, fecha_registro) VALUES
(1, 5,    '1111789456', 'Camila Andrea Hinestroza', '3154829101', 'camila.hinestroza@ejemplo.com', 'Av. Simón Bolívar # 14-28, Barrio El Centro', 'Edificio Bahía Apto 302', TRUE, NOW()),
(2, 6,    '1111654321', 'Andrés Felipe Angulo',     '3179203344', 'andres.angulo@ejemplo.com',     'Calle 6 # 32-15, Barrio Bellavista',          'Frente al parque principal', TRUE, NOW()),
(3, NULL, '94512890',   'Mariana Caicedo Hurtado',  '3185501122', 'mariana.caicedo@ejemplo.com',   'Carrera 4 # 2-19, Barrio Nayita',             'Casa blanca esquinera', TRUE, NOW());

-- 3. Categorias del menu
INSERT INTO categorias (id, nombre, descripcion, orden_visual, activa) VALUES
(1, 'Entradas del Litoral',        'Bocados tradicionales de mar y plátano verde para abrir el apetito', 1, TRUE),
(2, 'Platos Fuertes del Pacífico', 'Recetas ancestrales con pesca fresca, leche de coco y hierbas de azotea', 2, TRUE),
(3, 'Bebidas Tradicionales',       'Jugos naturales de frutas exóticas del Pacífico colombiano', 3, TRUE),
(4, 'Postres Artesanales',         'Dulces típicos elaborados con coco fresco, panela y especias', 4, TRUE);

-- 4. Platos del menu (incluye PLT-003 con stock bajo = 2 para pruebas de inventario)
INSERT INTO platos (id, categoria_id, codigo, nombre, descripcion, precio, stock, stock_minimo, tiempo_preparacion_min, disponible) VALUES
(1,  1, 'ENT-001', 'Empanadas de Piangua (x4)',            'Empanadas crocantes de maíz rellenas de piangua guisada con refrito pacífico', 16000.00, 30, 5, 12, TRUE),
(2,  1, 'ENT-002', 'Seviche de Camarón Pacífico',          'Camarón tigre marinado en limón mandarino, cebolla morada, cilantro cimarrón y leche de coco', 24000.00, 22, 5, 10, TRUE),
(3,  1, 'ENT-003', 'Patacones con Hogao y Queso Costeño',  'Tostones de plátano hartón verde acompañados de hogao criollo y queso fresco rallado', 14000.00, 35, 5, 10, TRUE),
(4,  2, 'PLT-001', 'Encocado de Pargo Rojo',               'Pargo rojo entero bañado en salsa cremosa de leche de coco, chillangua y poleo, con arroz con coco', 42000.00, 18, 5, 25, TRUE),
(5,  2, 'PLT-002', 'Arroz Atollado de Mariscos',           'Arroz meloso salteado con camarón, calamar, almeja, piangua y sofrito tradicional', 38000.00, 20, 5, 22, TRUE),
(6,  2, 'PLT-003', 'Cazuela Suprema de Mariscos',          'Cazuela gratinada de frutos del mar en reducción de coco y hierbas de azotea', 46000.00, 2,  5, 25, TRUE),
(7,  2, 'PLT-004', 'Triple Marino Tradicional',            'Combinación de camarón, piangua y pescado en salsa cremosa del litoral con patacones', 48000.00, 12, 5, 25, TRUE),
(8,  3, 'BEB-001', 'Jugo Natural de Borojó en Leche',      'Bebida energética tradicional preparada con pulpa fresca de borojó, leche fría y toque de canela', 9000.00,  40, 8, 5,  TRUE),
(9,  3, 'BEB-002', 'Limonada Cremosita de Coco',           'Limonada frappé elaborada con sumo de limón fresco y crema artesanal de coco', 11000.00, 35, 8, 5,  TRUE),
(10, 3, 'BEB-003', 'Jugo de Lulo Chocoano',                'Refrescante jugo de lulo natural endulzado suavemente', 8000.00,  40, 8, 5,  TRUE),
(11, 4, 'POS-001', 'Cocadas Artesanales del Litoral',      'Porción de cocadas horneadas con coco rallado fresco, miel de panela y clavos de olor', 10000.00, 25, 5, 5,  TRUE),
(12, 4, 'POS-002', 'Flan Casero de Coco y Caramelo',       'Flan suave de leche de coco bañado en caramelo dorado', 12000.00, 20, 5, 5,  TRUE);

-- 5. Mesas del restaurante
INSERT INTO mesas (id, codigo, capacidad, ubicacion, estado, activa) VALUES
(1, 'M-01', 2, 'Salón Principal', 'DISPONIBLE',    TRUE),
(2, 'M-02', 4, 'Salón Principal', 'DISPONIBLE',    TRUE),
(3, 'M-03', 4, 'Salón Principal', 'OCUPADA',       TRUE),
(4, 'M-04', 6, 'Terraza Marina',  'RESERVADA',     TRUE),
(5, 'M-05', 6, 'Terraza Marina',  'DISPONIBLE',    TRUE),
(6, 'M-06', 8, 'Salón VIP',       'DISPONIBLE',    TRUE),
(7, 'M-07', 2, 'Terraza Marina',  'DISPONIBLE',    TRUE),
(8, 'M-08', 4, 'Salón Principal', 'MANTENIMIENTO', TRUE);

-- 6. Reservas de demostracion
INSERT INTO reservas (id, codigo_reserva, cliente_id, mesa_id, registrado_por_id, fecha_reserva, hora_reserva, numero_personas, estado, observaciones, fecha_creacion) VALUES
(1, 'RES-2026-0001', 1, 4, 5, CURDATE(),                        '20:30:00', 4, 'CONFIRMADA', 'Celebración de aniversario junto a vista marina', DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(2, 'RES-2026-0002', 2, 6, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '13:00:00', 6, 'PENDIENTE',  'Almuerzo familiar de fin de semana',              DATE_SUB(NOW(), INTERVAL 1 HOUR)),
(3, 'RES-2026-0003', 3, 2, 2, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '12:30:00', 3, 'CUMPLIDA',   'Reserva atendida y facturada en salón',           DATE_SUB(NOW(), INTERVAL 1 DAY));

-- 7. Pedidos historicos y activos
INSERT INTO pedidos (id, numero_pedido, tipo, estado, cliente_id, mesa_id, reserva_id, mesero_id, domiciliario_id, direccion_entrega, telefono_contacto, subtotal, costo_domicilio, total, observaciones, motivo_cancelacion, fecha_creacion, fecha_actualizacion, fecha_cierre) VALUES
(1, 'PED-2026-0001', 'MESA',      'PAGADO',         3,    2,    3,    2,    NULL, NULL,                                           NULL,         106000.00, 0.00,    106000.00, 'Atención de reserva en salón principal', NULL, DATE_SUB(NOW(), INTERVAL 26 HOUR), DATE_SUB(NOW(), INTERVAL 25 HOUR), DATE_SUB(NOW(), INTERVAL 25 HOUR)),
(2, 'PED-2026-0002', 'DOMICILIO', 'PAGADO',         1,    NULL, NULL, NULL, 4,    'Av. Simón Bolívar # 14-28, Barrio El Centro',  '3154829101', 72000.00,  5000.00, 77000.00,  'Entregar en portería Edificio Bahía',    NULL, DATE_SUB(NOW(), INTERVAL 3 HOUR),  DATE_SUB(NOW(), INTERVAL 2 HOUR),  DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(3, 'PED-2026-0003', 'MESA',      'EN_PREPARACION', NULL, 3,    NULL, 2,    NULL, NULL,                                           NULL,         88000.00,  0.00,    88000.00,  'Cliente solicita seviche con poco picante', NULL, DATE_SUB(NOW(), INTERVAL 25 MINUTE), DATE_SUB(NOW(), INTERVAL 15 MINUTE), NULL),
(4, 'PED-2026-0004', 'DOMICILIO', 'LISTO',          2,    NULL, NULL, 2,    4,    'Calle 6 # 32-15, Barrio Bellavista',           '3179203344', 52000.00,  5000.00, 57000.00,  'Pago contraentrega acordado con cliente', NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE), DATE_SUB(NOW(), INTERVAL 5 MINUTE),  NULL);

-- 8. Detalles de cada pedido
INSERT INTO detalles_pedido (id, pedido_id, plato_id, cantidad, precio_unitario, subtotal, notas) VALUES
(1,  1, 4,  2, 42000.00, 84000.00, 'Término jugoso'),
(2,  1, 9,  2, 11000.00, 22000.00, 'Sin azúcar añadida'),
(3,  2, 5,  1, 38000.00, 38000.00, NULL),
(4,  2, 1,  1, 16000.00, 16000.00, 'Con ají casero aparte'),
(5,  2, 8,  2, 9000.00,  18000.00, NULL),
(6,  3, 2,  1, 24000.00, 24000.00, 'Bajo en picante'),
(7,  3, 7,  1, 48000.00, 48000.00, NULL),
(8,  3, 10, 2, 8000.00,  16000.00, 'Bien fríos'),
(9,  4, 4,  1, 42000.00, 42000.00, 'Empaque térmico'),
(10, 4, 11, 1, 10000.00, 10000.00, NULL);

-- 9. Pagos registrados de los pedidos cerrados
INSERT INTO pagos (id, pedido_id, registrado_por_id, metodo_pago, monto_total, monto_recibido, cambio, referencia_transaccion, fecha_pago, observaciones) VALUES
(1, 1, 2, 'EFECTIVO',      106000.00, 110000.00, 4000.00, 'TRX-EFE-2026-0001', DATE_SUB(NOW(), INTERVAL 25 HOUR), 'Cierre de cuenta en Mesa M-02'),
(2, 2, 4, 'TRANSFERENCIA', 77000.00,  77000.00,  0.00,    'TRX-TRF-2026-0002', DATE_SUB(NOW(), INTERVAL 2 HOUR),  'Pago verificado al entregar domicilio');

-- 10. Historial de estados para trazabilidad completa
INSERT INTO historial_estados_pedido (id, pedido_id, estado_anterior, estado_nuevo, usuario_id, comentario, fecha_cambio) VALUES
(1,  1, NULL,             'RECIBIDO',       2, 'Apertura de pedido desde reserva RES-2026-0003', DATE_SUB(NOW(), INTERVAL 26 HOUR)),
(2,  1, 'RECIBIDO',       'EN_PREPARACION', 3, 'Orden ingresada a fogones',                      DATE_SUB(NOW(), INTERVAL 1550 MINUTE)),
(3,  1, 'EN_PREPARACION', 'LISTO',          3, 'Platos terminados en cocina',                    DATE_SUB(NOW(), INTERVAL 1530 MINUTE)),
(4,  1, 'LISTO',          'ENTREGADO',      2, 'Platos servidos en mesa M-02',                   DATE_SUB(NOW(), INTERVAL 1525 MINUTE)),
(5,  1, 'ENTREGADO',      'PAGADO',         2, 'Pago en efectivo registrado',                    DATE_SUB(NOW(), INTERVAL 25 HOUR)),
(6,  2, NULL,             'RECIBIDO',       5, 'Pedido a domicilio creado por cliente web',      DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(7,  2, 'RECIBIDO',       'EN_PREPARACION', 3, 'En preparación para despacho',                   DATE_SUB(NOW(), INTERVAL 170 MINUTE)),
(8,  2, 'EN_PREPARACION', 'LISTO',          3, 'Empacado listo para domiciliario',               DATE_SUB(NOW(), INTERVAL 145 MINUTE)),
(9,  2, 'LISTO',          'ENTREGADO',      4, 'Entregado en Av. Simón Bolívar # 14-28',         DATE_SUB(NOW(), INTERVAL 122 MINUTE)),
(10, 2, 'ENTREGADO',      'PAGADO',         4, 'Transferencia electrónica confirmada',           DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(11, 3, NULL,             'RECIBIDO',       2, 'Pedido tomado en mesa M-03',                     DATE_SUB(NOW(), INTERVAL 25 MINUTE)),
(12, 3, 'RECIBIDO',       'EN_PREPARACION', 3, 'Preparando platos en cocina',                    DATE_SUB(NOW(), INTERVAL 15 MINUTE)),
(13, 4, NULL,             'RECIBIDO',       2, 'Pedido telefónico a domicilio asignado a Brayan', DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(14, 4, 'RECIBIDO',       'EN_PREPARACION', 3, 'En preparación prioritaria',                     DATE_SUB(NOW(), INTERVAL 14 MINUTE)),
(15, 4, 'EN_PREPARACION', 'LISTO',          3, 'Pedido empacado y listo para salida a ruta',     DATE_SUB(NOW(), INTERVAL 5 MINUTE));
