-- Per-team captain-only writing and voice-note support.
ALTER TABLE equipos
    ADD COLUMN solo_capitan_puede_escribir TINYINT(1) NOT NULL DEFAULT 0;

ALTER TABLE mensajes_chat_equipo
    MODIFY COLUMN tipo_mensaje ENUM('TEXTO', 'IMAGEN', 'AUDIO', 'SISTEMA_ALINEACION') NULL DEFAULT 'TEXTO',
    ADD COLUMN duracion_audio_segundos INT NULL;
