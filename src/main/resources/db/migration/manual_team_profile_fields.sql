-- Add the actual fields used by the team creation form.
ALTER TABLE equipos
    ADD COLUMN ciudad VARCHAR(100) NULL,
    ADD COLUMN descripcion VARCHAR(500) NULL,
    ADD COLUMN formato_preferido VARCHAR(30) NULL;
