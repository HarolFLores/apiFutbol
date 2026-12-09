-- Existing tournaments are considered approved. Captain-created tournaments
-- will be inserted as PENDIENTE and only appear publicly after approval.
ALTER TABLE torneos
    ADD COLUMN estado_aprobacion ENUM('PENDIENTE', 'APROBADO', 'RECHAZADO') NOT NULL DEFAULT 'APROBADO';
