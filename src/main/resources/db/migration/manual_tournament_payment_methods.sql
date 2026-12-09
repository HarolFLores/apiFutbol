-- Existing tournaments keep cash as their default payment method.
ALTER TABLE torneos
    ADD COLUMN medios_pago_inscripcion VARCHAR(60) NOT NULL DEFAULT 'EFECTIVO';
