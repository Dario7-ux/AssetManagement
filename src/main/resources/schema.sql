-- Se ejecuta en cada arranque. Solo crea las tablas que falten: no borra ni modifica datos.
-- Para reiniciar la base con datos de prueba use database.sql (ese sí borra las tablas).


CREATE TABLE IF NOT EXISTS departamentos (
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

CREATE TABLE IF NOT EXISTS empleados (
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

CREATE TABLE IF NOT EXISTS usuarios (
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

CREATE TABLE IF NOT EXISTS categorias (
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

CREATE TABLE IF NOT EXISTS activos (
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

CREATE TABLE IF NOT EXISTS asignaciones (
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

CREATE TABLE IF NOT EXISTS mantenimientos (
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
