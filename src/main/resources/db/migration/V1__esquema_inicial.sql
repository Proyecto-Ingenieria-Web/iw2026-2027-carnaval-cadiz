-- Esquema inicial (MySQL 8.4). Una migración ya aplicada no se modifica: los cambios van en V2, V3...
-- Los enumerados se guardan como texto para poder añadir valores sin alterar las tablas.

CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    username VARCHAR(60) NOT NULL,
    password_hash VARCHAR(120) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    rol VARCHAR(30) NOT NULL,
    activo BIT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_username UNIQUE (username)
);

CREATE TABLE ediciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    anio INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    fecha_inicio_inscripcion DATE,
    fecha_fin_inscripcion DATE,
    PRIMARY KEY (id),
    CONSTRAINT uk_ediciones_anio UNIQUE (anio)
);

CREATE TABLE penas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    localidad VARCHAR(100),
    descripcion VARCHAR(500),
    PRIMARY KEY (id),
    CONSTRAINT uk_penas_nombre UNIQUE (nombre)
);

CREATE TABLE fases (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    edicion_id BIGINT NOT NULL,
    categoria VARCHAR(20) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    orden INT NOT NULL,
    con_criba BIT NOT NULL,
    cerrada BIT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_fases_orden UNIQUE (edicion_id, categoria, orden),
    CONSTRAINT ck_fases_orden CHECK (orden >= 1),
    CONSTRAINT fk_fases_edicion FOREIGN KEY (edicion_id) REFERENCES ediciones (id)
);

CREATE TABLE agrupaciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    edicion_id BIGINT NOT NULL,
    pena_id BIGINT,
    representante_id BIGINT,
    nombre VARCHAR(150) NOT NULL,
    localidad VARCHAR(100) NOT NULL,
    categoria VARCHAR(20) NOT NULL,
    modalidad VARCHAR(20) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    orden_actuacion INT,
    premio VARCHAR(20),
    historica BIT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_agrupaciones_nombre UNIQUE (edicion_id, categoria, modalidad, nombre),
    CONSTRAINT fk_agrupaciones_edicion FOREIGN KEY (edicion_id) REFERENCES ediciones (id),
    CONSTRAINT fk_agrupaciones_pena FOREIGN KEY (pena_id) REFERENCES penas (id),
    CONSTRAINT fk_agrupaciones_representante FOREIGN KEY (representante_id) REFERENCES usuarios (id)
);

CREATE TABLE participantes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    agrupacion_id BIGINT NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    apellidos VARCHAR(120) NOT NULL,
    rol VARCHAR(30) NOT NULL,
    dni VARCHAR(20),
    email VARCHAR(120),
    telefono VARCHAR(20),
    PRIMARY KEY (id),
    CONSTRAINT fk_participantes_agrupacion FOREIGN KEY (agrupacion_id) REFERENCES agrupaciones (id)
);

CREATE TABLE fase_clasificadas (
    fase_id BIGINT NOT NULL,
    agrupacion_id BIGINT NOT NULL,
    PRIMARY KEY (fase_id, agrupacion_id),
    CONSTRAINT fk_fase_clasificadas_fase FOREIGN KEY (fase_id) REFERENCES fases (id),
    CONSTRAINT fk_fase_clasificadas_agrupacion FOREIGN KEY (agrupacion_id) REFERENCES agrupaciones (id)
);

CREATE TABLE sesiones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    edicion_id BIGINT NOT NULL,
    fase_id BIGINT,
    nombre VARCHAR(150) NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_sesiones_edicion FOREIGN KEY (edicion_id) REFERENCES ediciones (id),
    CONSTRAINT fk_sesiones_fase FOREIGN KEY (fase_id) REFERENCES fases (id)
);

CREATE TABLE sesion_agrupaciones (
    sesion_id BIGINT NOT NULL,
    agrupacion_id BIGINT NOT NULL,
    CONSTRAINT fk_sesion_agrupaciones_sesion FOREIGN KEY (sesion_id) REFERENCES sesiones (id),
    CONSTRAINT fk_sesion_agrupaciones_agrupacion FOREIGN KEY (agrupacion_id) REFERENCES agrupaciones (id)
);

CREATE TABLE puntuaciones (
    id BIGINT NOT NULL AUTO_INCREMENT,
    version BIGINT NOT NULL,
    agrupacion_id BIGINT NOT NULL,
    fase_id BIGINT NOT NULL,
    jurado_username VARCHAR(80) NOT NULL,
    presentacion DOUBLE NOT NULL,
    pasodobles DOUBLE NOT NULL,
    cuples DOUBLE NOT NULL,
    popurri DOUBLE NOT NULL,
    tipo DOUBLE NOT NULL,
    observaciones VARCHAR(500),
    publicada BIT NOT NULL,
    fecha_actualizacion DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_puntuaciones_jurado UNIQUE (agrupacion_id, fase_id, jurado_username),
    CONSTRAINT fk_puntuaciones_agrupacion FOREIGN KEY (agrupacion_id) REFERENCES agrupaciones (id),
    CONSTRAINT fk_puntuaciones_fase FOREIGN KEY (fase_id) REFERENCES fases (id)
);

CREATE TABLE materiales_historicos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    agrupacion_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    texto VARCHAR(10000),
    enlace VARCHAR(500),
    PRIMARY KEY (id),
    CONSTRAINT fk_materiales_historicos_agrupacion FOREIGN KEY (agrupacion_id) REFERENCES agrupaciones (id)
);
