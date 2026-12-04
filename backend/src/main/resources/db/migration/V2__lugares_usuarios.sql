CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE lugares (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(200) NOT NULL,
    descripcion VARCHAR(4000) NOT NULL,
    latitud DOUBLE PRECISION NOT NULL,
    longitud DOUBLE PRECISION NOT NULL,
    categoria_id BIGINT NOT NULL REFERENCES categorias (id)
);

CREATE INDEX lugares_categoria_id_idx ON lugares (categoria_id);

CREATE TABLE permisos (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE roles (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE rol_permisos (
    rol_id BIGINT NOT NULL REFERENCES roles (id),
    permiso_id BIGINT NOT NULL REFERENCES permisos (id),
    PRIMARY KEY (rol_id, permiso_id)
);

CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE usuario_roles (
    usuario_id BIGINT NOT NULL REFERENCES usuarios (id),
    rol_id BIGINT NOT NULL REFERENCES roles (id),
    PRIMARY KEY (usuario_id, rol_id)
);

INSERT INTO permisos (nombre) VALUES
    ('read lugares'),
    ('write lugares');

INSERT INTO roles (nombre) VALUES
    ('read-only lugares'),
    ('edit lugares');

INSERT INTO rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
JOIN permisos p ON p.nombre = 'read lugares'
WHERE r.nombre = 'read-only lugares';

INSERT INTO rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
JOIN permisos p ON p.nombre IN ('read lugares', 'write lugares')
WHERE r.nombre = 'edit lugares';
