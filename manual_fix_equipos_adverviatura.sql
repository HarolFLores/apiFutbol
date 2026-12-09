-- Production has an extra required column named "adverviatura".
-- The API and canonical schema use the nullable column "abreviatura".
-- Give the unexpected legacy column an empty default so team inserts can proceed.
-- Run against the app_futbol database once.
ALTER TABLE equipos ALTER COLUMN adverviatura SET DEFAULT '';
