-- =============================================================================
-- GESTIÓN DE EQUIPOS - BASE DE DATOS (PostgreSQL 14 o superior)
-- =============================================================================
-- CÓMO USARLO
--   1. En pgAdmin crea una base vacía llamada: asset_management_db
--   2. Abre Query Tool SOBRE ESA BASE, carga este archivo y ejecútalo completo (F5).
--   3. En AssetManagement/src/main/resources/application-postgres.yaml pon el
--      puerto y la contraseña de TU PostgreSQL.
--
-- No borra nada: si las tablas ya existen, da error y no cambia la base.
--
-- CUENTAS DE PRUEBA (contraseña de todas: admin123)
--   admin       -> Administrador
--   operador    -> Gestor
--   juan.perez  -> Empleado
-- =============================================================================

BEGIN;

-- ===================== TABLAS =====================

-- Tabla: departamentos (tiene empleados; controla ubicación y presupuesto)
CREATE TABLE departamentos (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    edificio VARCHAR(100),
    piso VARCHAR(50),
    presupuesto_maximo NUMERIC(14, 2) NOT NULL DEFAULT 50000.00,
    valor_actual_activos NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Tabla: empleados (pertenece a departamentos; reporta mantenimientos; recibe asignaciones; tiene usuario)
CREATE TABLE empleados (
    id BIGSERIAL PRIMARY KEY,
    departamento_id BIGINT NOT NULL,
    cedula VARCHAR(20) NOT NULL UNIQUE,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    cargo VARCHAR(100),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_empleado_departamento FOREIGN KEY (departamento_id) REFERENCES departamentos(id) ON DELETE RESTRICT
);

-- Tabla: usuarios (pertenece a un empleado; gestiona asignaciones; atiende mantenimientos)
CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    empleado_id BIGINT UNIQUE,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(150) UNIQUE,
    password VARCHAR(255) NOT NULL,
    rol VARCHAR(50) NOT NULL DEFAULT 'USER',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_usuario_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id) ON DELETE SET NULL
);

-- Tabla: categorias (clasifica activos; define depreciación y stock_minimo)
CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    vida_util_anios INT NOT NULL DEFAULT 5,
    tasa_depreciacion_anual NUMERIC(5, 2) NOT NULL DEFAULT 20.00,
    stock_minimo INT NOT NULL DEFAULT 1,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Tabla: activos (clasificado por categorias; participa en asignaciones y mantenimientos)
CREATE TABLE activos (
    id BIGSERIAL PRIMARY KEY,
    codigo_inventario VARCHAR(50) NOT NULL UNIQUE,
    nombre VARCHAR(150) NOT NULL,
    marca VARCHAR(100),
    modelo VARCHAR(100),
    numero_serie VARCHAR(100) NOT NULL UNIQUE,
    costo_adquisicion NUMERIC(14, 2) NOT NULL,
    moneda VARCHAR(10) NOT NULL DEFAULT 'USD',
    estado VARCHAR(30) NOT NULL DEFAULT 'DISPONIBLE', -- DISPONIBLE, ASIGNADO, EN_MANTENIMIENTO, DE_BAJA
    fecha_adquisicion DATE NOT NULL,
    fin_garantia DATE,
    categoria_id BIGINT NOT NULL,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activo_categoria FOREIGN KEY (categoria_id) REFERENCES categorias(id) ON DELETE RESTRICT
);

-- Tabla: asignaciones (activo_id -> activos; empleado_id [recibe] -> empleados; gestor_id [gestiona] -> usuarios)
CREATE TABLE asignaciones (
    id BIGSERIAL PRIMARY KEY,
    activo_id BIGINT NOT NULL,
    empleado_id BIGINT NOT NULL,
    gestor_id BIGINT NOT NULL,
    fecha_asignacion DATE NOT NULL,
    fecha_devolucion DATE,
    es_prestamo BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_limite_devolucion DATE,
    estado_asignacion VARCHAR(30) NOT NULL DEFAULT 'ACTIVA', -- ACTIVA, DEVUELTO
    observaciones TEXT,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_asignacion_activo FOREIGN KEY (activo_id) REFERENCES activos(id) ON DELETE RESTRICT,
    CONSTRAINT fk_asignacion_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id) ON DELETE RESTRICT,
    CONSTRAINT fk_asignacion_gestor FOREIGN KEY (gestor_id) REFERENCES usuarios(id) ON DELETE RESTRICT
);

-- Tabla: mantenimientos (activo_id -> activos; empleado_id [reporta] -> empleados; usuario_id [atiende] -> usuarios)
CREATE TABLE mantenimientos (
    id BIGSERIAL PRIMARY KEY,
    activo_id BIGINT NOT NULL,
    empleado_id BIGINT NOT NULL,
    usuario_id BIGINT,
    tipo VARCHAR(30) NOT NULL DEFAULT 'FALLA_REPORTADA', -- FALLA_REPORTADA, PREVENTIVO, CORRECTIVO
    descripcion TEXT NOT NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'ABIERTO', -- ABIERTO, EN_PROCESO, RESUELTO
    fecha_reporte TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_resolucion TIMESTAMP WITHOUT TIME ZONE,
    creado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    modificado TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mantenimiento_activo FOREIGN KEY (activo_id) REFERENCES activos(id) ON DELETE RESTRICT,
    CONSTRAINT fk_mantenimiento_empleado_reporta FOREIGN KEY (empleado_id) REFERENCES empleados(id) ON DELETE RESTRICT,
    CONSTRAINT fk_mantenimiento_usuario_atiende FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE SET NULL
);

-- Índices
CREATE INDEX idx_empleados_departamento ON empleados(departamento_id);
CREATE INDEX idx_activos_estado ON activos(estado);
CREATE INDEX idx_activos_fin_garantia ON activos(fin_garantia);
CREATE INDEX idx_activos_categoria ON activos(categoria_id);
CREATE INDEX idx_asignaciones_prestamo_activo ON asignaciones(es_prestamo, estado_asignacion, fecha_limite_devolucion);
CREATE INDEX idx_mantenimientos_estado ON mantenimientos(estado);
CREATE INDEX idx_mantenimientos_empleado ON mantenimientos(empleado_id);
CREATE INDEX idx_mantenimientos_usuario ON mantenimientos(usuario_id);

-- ===================== DATOS INICIALES =====================

INSERT INTO departamentos (codigo, nombre, edificio, piso, presupuesto_maximo, valor_actual_activos) VALUES
('TI-01', 'Tecnología de la Información', 'Edificio Central', 'Piso 3', 35000.00, 0.00),
('FIN-01', 'Finanzas y Contabilidad', 'Edificio Central', 'Piso 2', 20000.00, 890.00),
('LOG-01', 'Logística y Operaciones', 'Edificio Operativo', 'Planta Baja', 40000.00, 0.00);

INSERT INTO empleados (departamento_id, cedula, nombres, apellidos, cargo) VALUES
((SELECT id FROM departamentos WHERE codigo = 'TI-01'), '1710000009', 'Carlos', 'Mendoza', 'Administrador de Sistemas'),
((SELECT id FROM departamentos WHERE codigo = 'TI-01'), '1710000017', 'Laura', 'Gómez', 'Coordinadora de Soporte TI'),
((SELECT id FROM departamentos WHERE codigo = 'FIN-01'), '1710000025', 'Juan', 'Pérez', 'Analista Financiero');

-- Contraseña cifrada con BCrypt: admin123
INSERT INTO usuarios (empleado_id, username, email, password, rol) VALUES
((SELECT id FROM empleados WHERE cedula = '1710000009'), 'admin', 'admin@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'ADMIN'),
((SELECT id FROM empleados WHERE cedula = '1710000017'), 'operador', 'soporte.ti@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'GESTOR'),
((SELECT id FROM empleados WHERE cedula = '1710000025'), 'juan.perez', 'juan.perez@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'EMPLEADO');

-- Tasas máximas de Ecuador: Reglamento a la Ley de Régimen Tributario Interno, art. 28, numeral 6.
--   Equipos de cómputo 33 % | Vehículos 20 % | Equipos y muebles 10 % | Inmuebles 5 %
--   https://derechoecuador.com/depreciaciones-de-activos-fijos/
INSERT INTO categorias (codigo, nombre, descripcion, vida_util_anios, tasa_depreciacion_anual, stock_minimo) VALUES
('LAPT', 'Laptops', 'Computadoras portátiles corporativas', 3, 33.00, 2),
('SERV', 'Servidores', 'Servidores rack y torre', 3, 33.00, 1),
('MONI', 'Monitores', 'Pantallas y monitores de escritorio', 3, 33.00, 2),
('IMPR', 'Impresoras', 'Impresoras multifunción y láser de red', 3, 33.00, 1),
('RED', 'Redes', 'Routers, switches y puntos de acceso', 3, 33.00, 1),
('MOBI', 'Muebles', 'Sillas, escritorios y archivadores', 10, 10.00, 1),
('VEHI', 'Vehículos', 'Autos, camionetas y motos', 5, 20.00, 1);

-- Productos y precios reales, publicados por tiendas de Ecuador y consultados el 30/12/2026:
--   Latitude 5450       https://notebookplazaec.com/product/laptop-dell-latitude-5450/
--   ThinkBook 14 G7     https://notebookplazaec.com/product/laptop-lenovo-thinkbook-14-g7-iml/
--   PowerEdge T160      https://ecuadana.com/producto/t160/
--   Dell P2425H         https://www.helpcompartes.com (producto 5397184821701)
--   Epson L5590         https://mtec-ec.com/producto/epson-ecotank-l5590-impresora-multifuncion-wireless-4-en-1/
--   TP-Link TL-SG3428   https://mtec-ec.com/producto/tp-link-tl-sg3428-switch-24-puertos-gigabit-l2-4-sfp/
--   Silla Fidenas       https://www.decoart.com.ec/product-page/silla-ergon%C3%B3mica-fidenas
--   Chevrolet Groove    https://www.autosiglo.com.ec/vehiculo/1992474
-- Los números de serie y las fechas de compra y garantía son de ejemplo: cámbialos por los de tu factura.
INSERT INTO activos (codigo_inventario, nombre, marca, modelo, numero_serie, costo_adquisicion, estado, fecha_adquisicion, fin_garantia, categoria_id) VALUES
('ACT-0001', 'Laptop Dell Latitude 5450', 'Dell', 'Latitude 5450', 'EJEMPLO-0001', 890.00, 'ASIGNADO', '2026-01-15', '2027-01-15', (SELECT id FROM categorias WHERE codigo = 'LAPT')),
('ACT-0002', 'Laptop Lenovo ThinkBook 14 G7', 'Lenovo', 'ThinkBook 14 G7 IML', 'EJEMPLO-0002', 720.00, 'DISPONIBLE', '2026-02-01', '2027-02-01', (SELECT id FROM categorias WHERE codigo = 'LAPT')),
('ACT-0003', 'Servidor Dell PowerEdge T160', 'Dell', 'PowerEdge T160', 'EJEMPLO-0003', 1375.00, 'DISPONIBLE', '2026-01-10', NULL, (SELECT id FROM categorias WHERE codigo = 'SERV')),
('ACT-0004', 'Monitor Dell P2425H 24"', 'Dell', 'P2425H', 'EJEMPLO-0004', 359.07, 'DISPONIBLE', '2026-01-20', NULL, (SELECT id FROM categorias WHERE codigo = 'MONI')),
('ACT-0005', 'Impresora Epson EcoTank L5590', 'Epson', 'EcoTank L5590', 'EJEMPLO-0005', 395.00, 'DISPONIBLE', '2026-03-05', NULL, (SELECT id FROM categorias WHERE codigo = 'IMPR')),
('ACT-0006', 'Switch TP-Link TL-SG3428', 'TP-Link', 'TL-SG3428', 'EJEMPLO-0006', 170.00, 'DISPONIBLE', '2026-03-05', NULL, (SELECT id FROM categorias WHERE codigo = 'RED')),
('ACT-0007', 'Silla ejecutiva ergonómica Fidenas', 'Deco Art', 'Fidenas', 'EJEMPLO-0007', 140.00, 'DISPONIBLE', '2026-04-10', NULL, (SELECT id FROM categorias WHERE codigo = 'MOBI')),
('ACT-0008', 'Chevrolet Groove LTZ 2027', 'Chevrolet', 'Groove LTZ', 'EJEMPLO-0008', 19799.00, 'DISPONIBLE', '2026-10-20', NULL, (SELECT id FROM categorias WHERE codigo = 'VEHI'));

INSERT INTO asignaciones (activo_id, empleado_id, gestor_id, fecha_asignacion, estado_asignacion, observaciones) VALUES
((SELECT id FROM activos WHERE codigo_inventario = 'ACT-0001'),
 (SELECT id FROM empleados WHERE cedula = '1710000025'),
 (SELECT id FROM usuarios WHERE username = 'operador'),
 '2026-01-20', 'ACTIVA', 'Entrega de laptop principal.');

COMMIT;
