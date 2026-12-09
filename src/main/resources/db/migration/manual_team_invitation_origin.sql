-- Run once against app_futbol before deploying invitation inbox support.
-- Existing pending memberships keep SOLICITUD because their original source
-- cannot be reconstructed from the old schema.
ALTER TABLE miembros_equipo
    ADD COLUMN origen_membresia VARCHAR(20) NOT NULL DEFAULT 'SOLICITUD';
