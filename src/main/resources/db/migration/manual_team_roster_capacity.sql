-- Per-team roster limit. Tournament enrollment limits remain stored on torneos.
ALTER TABLE equipos
    ADD COLUMN capacidad_plantel INT NOT NULL DEFAULT 14;

UPDATE equipos
SET capacidad_plantel = 22
WHERE UPPER(COALESCE(formato_preferido, '')) LIKE '%11%'
  AND capacidad_plantel = 14;
