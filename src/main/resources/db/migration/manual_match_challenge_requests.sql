CREATE TABLE IF NOT EXISTS solicitudes_reto_partido (
    id_solicitud_reto BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_partido BIGINT NOT NULL,
    id_equipo_reto BIGINT NOT NULL,
    id_capitan_solicitante BIGINT NOT NULL,
    estado ENUM('PENDIENTE', 'ACEPTADO', 'RECHAZADO') NOT NULL DEFAULT 'PENDIENTE',
    fecha_solicitud DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_decision DATETIME NULL,
    UNIQUE KEY uk_reto_partido_equipo (id_partido, id_equipo_reto),
    FOREIGN KEY (id_partido) REFERENCES partidos(id_partido) ON DELETE CASCADE,
    FOREIGN KEY (id_equipo_reto) REFERENCES equipos(id_equipo) ON DELETE CASCADE,
    FOREIGN KEY (id_capitan_solicitante) REFERENCES usuarios(id_usuario)
);

-- Keep the notification enum aligned with Notificacion.TipoNotificacion.
-- Some existing AWS databases were created before RETO_RECIBIDO was added.
ALTER TABLE notificaciones
    MODIFY COLUMN tipo_notificacion ENUM(
        'RETO_RECIBIDO', 'RESERVA_CONFIRMADA', 'DESIGNACION_ARBITRAL',
        'GOL_EN_VIVO', 'PAGO_RECIBIDO', 'INSCRIPCION_TORNEO', 'SISTEMA'
    ) NOT NULL;
