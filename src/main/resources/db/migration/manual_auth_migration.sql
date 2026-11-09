-- Ejecutar una sola vez en una base creada antes del flujo de autenticación.
-- Conserva usuarios existentes y obliga a verificar el correo en el próximo login.
ALTER TABLE usuarios
    ADD COLUMN email_verificado BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE verificaciones_usuario (
    id_verificacion BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario BIGINT NOT NULL,
    proposito ENUM('REGISTRO', 'INICIO_SESION') NOT NULL,
    codigo_hash CHAR(64) NOT NULL,
    fecha_expiracion DATETIME NOT NULL,
    intentos INT NOT NULL DEFAULT 0,
    usado_en DATETIME NULL,
    fecha_creacion DATETIME NOT NULL,
    INDEX idx_verificacion_usuario_estado (id_usuario, proposito, usado_en, fecha_creacion),
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON DELETE CASCADE
);

CREATE TABLE sesiones_usuario (
    id_sesion BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario BIGINT NOT NULL,
    refresh_token_hash CHAR(64) NOT NULL UNIQUE,
    fecha_expiracion DATETIME NOT NULL,
    revocado_en DATETIME NULL,
    fecha_creacion DATETIME NOT NULL,
    INDEX idx_sesion_usuario_expiracion (id_usuario, fecha_expiracion),
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario) ON DELETE CASCADE
);

INSERT IGNORE INTO roles (nombre) VALUES
    ('JUGADOR_LIBRE'),
    ('JUGADOR_CON_EQUIPO'),
    ('CAPITAN'),
    ('ARBITRO'),
    ('ADMIN_CANCHA'),
    ('SUPERADMIN');

INSERT IGNORE INTO roles (nombre) VALUES
    ('JUGADOR_LIBRE'),
    ('JUGADOR_CON_EQUIPO'),
    ('CAPITAN'),
    ('ARBITRO'),
    ('ADMIN_CANCHA'),
    ('SUPERADMIN');
