-- Run once against app_futbol before deploying player reservation approvals.
-- PENDIENTE_APROBACION must be stored as a string state, not as the old MySQL enum.
ALTER TABLE reservas_cancha
    MODIFY COLUMN estado_reserva VARCHAR(32) NOT NULL;
