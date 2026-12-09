-- Run once in app_futbol before deploying tournament court assignment support.
CREATE TABLE torneo_canchas (
    id_torneo BIGINT NOT NULL,
    id_cancha BIGINT NOT NULL,
    PRIMARY KEY (id_torneo, id_cancha),
    CONSTRAINT fk_torneo_canchas_torneo
        FOREIGN KEY (id_torneo) REFERENCES torneos (id_torneo) ON DELETE CASCADE,
    CONSTRAINT fk_torneo_canchas_cancha
        FOREIGN KEY (id_cancha) REFERENCES canchas (id_cancha) ON DELETE CASCADE
) ENGINE=InnoDB;
