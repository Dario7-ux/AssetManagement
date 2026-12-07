-- =============================================================================
-- ASSET MANAGEMENT - SCRIPT DE BASE DE DATOS POSTGRESQL (asset_management_db)
-- Puerto configurado por defecto: 5433 (o 5432) | Usuario: postgres
-- =============================================================================

-- 1. Crear base de datos (ejecutar en pgAdmin o psql si no existe aún):
-- CREATE DATABASE asset_management_db;

-- 2. Limpieza de tablas previas (en orden de dependencias)
DROP TABLE IF EXISTS mantenimientos CASCADE;
DROP TABLE IF EXISTS asignaciones CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;
DROP TABLE IF EXISTS empleados CASCADE;
DROP TABLE IF EXISTS activos CASCADE;
DROP TABLE IF EXISTS departamentos CASCADE;
DROP TABLE IF EXISTS categorias CASCADE;

-- 3. Tabla: departamentos (tiene empleados; controla ubicación y presupuesto)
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

-- 4. Tabla: empleados (pertenece a departamentos; reporta mantenimientos; recibe asignaciones; tiene usuario)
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

-- 5. Tabla: usuarios (pertenece a un empleado; gestiona asignaciones; atiende mantenimientos)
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

-- 6. Tabla: categorias (clasifica activos; define depreciación y stock_minimo)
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

-- 7. Tabla: activos (clasificado por categorias; participa en asignaciones y mantenimientos)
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

-- 8. Tabla: asignaciones (activo_id -> activos; empleado_id [recibe] -> empleados; gestor_id [gestiona] -> usuarios)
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

-- 9. Tabla: mantenimientos (activo_id -> activos; empleado_id [reporta] -> empleados; usuario_id [atiende] -> usuarios)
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

-- 10. Índices
CREATE INDEX idx_empleados_departamento ON empleados(departamento_id);
CREATE INDEX idx_activos_estado ON activos(estado);
CREATE INDEX idx_activos_fin_garantia ON activos(fin_garantia);
CREATE INDEX idx_activos_categoria ON activos(categoria_id);
CREATE INDEX idx_asignaciones_prestamo_activo ON asignaciones(es_prestamo, estado_asignacion, fecha_limite_devolucion);
CREATE INDEX idx_mantenimientos_estado ON mantenimientos(estado);
CREATE INDEX idx_mantenimientos_empleado ON mantenimientos(empleado_id);
CREATE INDEX idx_mantenimientos_usuario ON mantenimientos(usuario_id);

-- =============================================================================
-- 11. DATOS DE PRUEBA INICIALES (SEED DATA)
-- =============================================================================

-- Usuarios iniciales (password BCrypt de 'admin123')
INSERT INTO usuarios (username, password, rol, activo) VALUES
('admin', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'ADMIN', true),
('operador', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'USER', true),
('juan.perez', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'USER', true)
ON CONFLICT (username) DO UPDATE
SET password = EXCLUDED.password, rol = EXCLUDED.rol;

-- Categorías
INSERT INTO categorias (codigo, nombre, descripcion, vida_util_anios, tasa_depreciacion_anual) VALUES
('COMP', 'Equipos de Computo', 'Laptops, computadoras de escritorio, workstations', 3, 33.33),
('SERV', 'Servidores y Redes', 'Servidores rack, switches, routers, firewalls', 5, 20.00),
('MOBI', 'Mobiliario y Enseres', 'Escritorios, sillas ergonomicas, estanterias', 10, 10.00),
('VEHI', 'Vehiculos Operativos', 'Camionetas de logistica, motocicletas de entrega', 5, 20.00);

-- Departamentos
INSERT INTO departamentos (codigo, nombre, edificio, piso, presupuesto_maximo, valor_actual_activos) VALUES
('TI-01', 'Tecnologia de la Informacion', 'Edificio Central', 'Piso 3', 35000.00, 0.00),
('FIN-01', 'Finanzas y Contabilidad', 'Edificio Central', 'Piso 2', 20000.00, 3100.00),
('LOG-01', 'Logistica y Operaciones', 'Edificio Operativo', 'Planta Baja', 40000.00, 0.00);

INSERT INTO empleados (departamento_id, cedula, nombres, apellidos, cargo) VALUES
(1, '1710000001', 'Carlos', 'Mendoza', 'Administrador de Sistemas'),
(1, '1710000002', 'Laura', 'Gomez', 'Coordinadora de Soporte TI'),
(2, '1710000003', 'Juan', 'Perez', 'Analista Financiero');

-- Usuarios iniciales (password BCrypt de 'admin123')
INSERT INTO usuarios (empleado_id, username, email, password, rol, activo) VALUES
(1, 'admin', 'admin@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'ADMIN', true),
(2, 'operador', 'soporte.ti@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'GESTOR', true),
(3, 'juan.perez', 'juan.perez@empresa.local', '$2a$10$CpkoQnPZgLWaqjEyBPSB1uxiKeP8WJgt5c4VMHMxTGt0.9q23FTWq', 'EMPLEADO', true)
ON CONFLICT (username) DO UPDATE 
SET empleado_id = EXCLUDED.empleado_id, email = EXCLUDED.email, password = EXCLUDED.password, rol = EXCLUDED.rol;

INSERT INTO categorias (codigo, nombre, descripcion, vida_util_anios, tasa_depreciacion_anual, stock_minimo) VALUES
('LAPT', 'Laptops', 'Computadoras portatiles corporativas', 3, 33.33, 2),
('SERV', 'Servidores', 'Servidores rack y torre', 5, 20.00, 1),
('MONI', 'Monitores', 'Pantallas y monitores de escritorio', 4, 25.00, 2),
('IMPR', 'Impresoras', 'Impresoras multifuncion y laser de red', 4, 25.00, 1),
('RED', 'Redes (Routers y Switches)', 'Equipos de conectividad, routers, switches y APs', 5, 20.00, 1),
('TELE', 'Telefonos IP', 'Telefonos de escritorio VoIP y corporativos', 4, 25.00, 2),
('PERI', 'Perifericos', 'Teclados, mouses, docking stations, webcams', 3, 33.33, 5);

INSERT INTO activos (codigo_inventario, nombre, marca, modelo, numero_serie, costo_adquisicion, moneda, estado, fecha_adquisicion, fin_garantia, categoria_id) VALUES
('ACT-LAPT-001', 'Laptop Dell Precision 5570', 'Dell', 'Precision 5570', 'SN-DELL-883921', 2500.00, 'USD', 'ASIGNADO', '2026-01-15', '2029-01-15', 1),
('ACT-LAPT-002', 'MacBook Pro 16 M3 Max', 'Apple', 'MacBook Pro 16', 'SN-APPL-992102', 3200.00, 'USD', 'DISPONIBLE', '2026-02-01', '2028-02-01', 1),
('ACT-SERV-001', 'Servidor PowerEdge R750', 'Dell', 'PowerEdge R750', 'SN-RACK-004412', 4300.00, 'USD', 'DISPONIBLE', '2026-01-10', '2031-01-10', 2),
('ACT-MONI-001', 'Monitor Dell UltraSharp 27', 'Dell', 'U2723QE', 'SN-MON-551299', 600.00, 'USD', 'ASIGNADO', '2026-01-20', '2029-01-20', 3),
('ACT-RED-001', 'Switch Cisco Catalyst 2960', 'Cisco', 'WS-C2960X', 'SN-CSC-774120', 600.00, 'USD', 'DISPONIBLE', '2026-02-10', '2031-02-10', 5);

INSERT INTO asignaciones (activo_id, empleado_id, gestor_id, fecha_asignacion, es_prestamo, fecha_limite_devolucion, estado_asignacion, observaciones) VALUES
(1, 3, 2, '2026-01-20', FALSE, NULL, 'ACTIVA', 'Entrega de laptop principal para analista financiero.'),
(4, 3, 2, '2026-11-25', TRUE, '2026-12-05', 'ACTIVA', 'Prestamo temporal de monitor adicional para cierre mensual.');

-- En mantenimientos: empleado_id (3 = Juan Perez) reporta; usuario_id (2 = operador) atiende
INSERT INTO mantenimientos (activo_id, empleado_id, usuario_id, tipo, descripcion, estado) VALUES
(1, 3, 2, 'FALLA_REPORTADA', 'El cargador USB-C presenta falsos contactos al mover el cable.', 'EN_PROCESO');
