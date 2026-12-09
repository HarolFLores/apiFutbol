-- Persistent roster entries for invited players who do not have an account.
CREATE TABLE IF NOT EXISTS equipo_jugadores_invitados (
    id_invitado BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_equipo BIGINT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    posicion VARCHAR(20) NULL,
    dorsal INT NULL,
    rating_estimado INT NOT NULL DEFAULT 70,
    titular TINYINT(1) NOT NULL DEFAULT 0,
    coord_x DECIMAL(5,4) NOT NULL DEFAULT 0.5000,
    coord_y DECIMAL(5,4) NOT NULL DEFAULT 0.5000,
    CONSTRAINT fk_equipo_jugador_invitado_equipo FOREIGN KEY (id_equipo)
        REFERENCES equipos(id_equipo) ON DELETE CASCADE,
    INDEX idx_equipo_jugadores_invitados_equipo (id_equipo)
);
