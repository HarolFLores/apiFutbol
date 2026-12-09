-- BORRADO DEL MÓDULO ADMIN_CANCHA PARA PRUEBAS DESDE CERO.
-- Ejecuta primero preview_reset_admin_cancha.sql y confirma el esquema seleccionado.
-- Limpia sedes, canchas, turnos, reservas, torneos y sus datos dependientes.
-- Conserva equipos y cuentas ADMIN_CANCHA que tengan datos de otros módulos/roles.
-- Elimina una cuenta ADMIN_CANCHA únicamente si era su único rol y no tiene
-- referencias restantes en módulos de jugadores, árbitros, equipos, partidos o pagos.
-- Ejecutar en una conexión DBeaver a MySQL 8 con autocommit activado normalmente.
-- Si una sentencia da error antes del COMMIT, ejecuta ROLLBACK inmediatamente.

DROP TEMPORARY TABLE IF EXISTS tmp_ac_users;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_venues;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_courts;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_reservations;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_tournaments;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_matches;
DROP TEMPORARY TABLE IF EXISTS tmp_ac_bets;

CREATE TEMPORARY TABLE tmp_ac_users (id_usuario BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_venues (id_local BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_courts (id_cancha BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_reservations (id_reserva BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_tournaments (id_torneo BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_matches (id_partido BIGINT PRIMARY KEY) ENGINE=InnoDB;
CREATE TEMPORARY TABLE tmp_ac_bets (id_apuesta BIGINT PRIMARY KEY) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_ac_users (id_usuario)
SELECT DISTINCT ur.id_usuario
FROM usuario_roles ur
JOIN roles r ON r.id_rol = ur.id_rol
WHERE r.nombre = 'ADMIN_CANCHA';

INSERT IGNORE INTO tmp_ac_venues (id_local)
SELECT l.id_local FROM locales_deportivos l
JOIN tmp_ac_users u ON u.id_usuario = l.id_propietario;

INSERT IGNORE INTO tmp_ac_courts (id_cancha)
SELECT c.id_cancha FROM canchas c
JOIN tmp_ac_venues l ON l.id_local = c.id_local;

INSERT IGNORE INTO tmp_ac_reservations (id_reserva)
SELECT r.id_reserva FROM reservas_cancha r
JOIN tmp_ac_courts c ON c.id_cancha = r.id_cancha;

INSERT IGNORE INTO tmp_ac_tournaments (id_torneo)
SELECT DISTINCT t.id_torneo
FROM torneos t
LEFT JOIN tmp_ac_venues l ON l.id_local = t.id_local
JOIN tmp_ac_users u ON u.id_usuario = t.id_organizador OR l.id_local IS NOT NULL;

INSERT IGNORE INTO tmp_ac_matches (id_partido)
SELECT p.id_partido FROM partidos p
WHERE p.id_reserva IN (SELECT id_reserva FROM tmp_ac_reservations)
   OR p.id_torneo IN (SELECT id_torneo FROM tmp_ac_tournaments);

INSERT IGNORE INTO tmp_ac_bets (id_apuesta)
SELECT a.id_apuesta FROM retos_apuestas a
JOIN tmp_ac_matches p ON p.id_partido = a.id_partido;

-- La lista temporal ya está materializada. Todas las filas de negocio se borran
-- dentro de esta transacción; las cuentas se evalúan al final para preservar otros módulos.
START TRANSACTION;

-- La columna id_referencia es polimórfica: para RESERVA_CANCHA guarda id_reserva
-- y para INSCRIPCION_TORNEO el esquema documenta id_torneo.
DELETE FROM transacciones_pago
WHERE (concepto = 'RESERVA_CANCHA'
       AND id_referencia IN (SELECT id_reserva FROM tmp_ac_reservations))
   OR (concepto = 'INSCRIPCION_TORNEO'
       AND id_referencia IN (SELECT id_torneo FROM tmp_ac_tournaments));

DELETE FROM participantes_apuesta
WHERE id_apuesta IN (SELECT id_apuesta FROM tmp_ac_bets);
DELETE FROM retos_apuestas
WHERE id_apuesta IN (SELECT id_apuesta FROM tmp_ac_bets);

DELETE FROM designaciones_arbitro
WHERE id_partido IN (SELECT id_partido FROM tmp_ac_matches);
DELETE FROM actas_partido
WHERE id_partido IN (SELECT id_partido FROM tmp_ac_matches);
DELETE FROM eventos_partido
WHERE id_partido IN (SELECT id_partido FROM tmp_ac_matches);
DELETE FROM resenas_post_partido
WHERE id_partido IN (SELECT id_partido FROM tmp_ac_matches)
   OR id_cancha_evaluada IN (SELECT id_cancha FROM tmp_ac_courts);
DELETE FROM partidos
WHERE id_partido IN (SELECT id_partido FROM tmp_ac_matches);

DELETE FROM torneo_recompensas
WHERE id_torneo IN (SELECT id_torneo FROM tmp_ac_tournaments);
DELETE FROM tabla_posiciones_torneo
WHERE id_torneo IN (SELECT id_torneo FROM tmp_ac_tournaments);
DELETE FROM inscripciones_torneo
WHERE id_torneo IN (SELECT id_torneo FROM tmp_ac_tournaments);
DELETE FROM torneos
WHERE id_torneo IN (SELECT id_torneo FROM tmp_ac_tournaments);

DELETE FROM reservas_cancha
WHERE id_reserva IN (SELECT id_reserva FROM tmp_ac_reservations);
DELETE FROM turnos_cancha
WHERE id_cancha IN (SELECT id_cancha FROM tmp_ac_courts);
DELETE FROM canchas
WHERE id_cancha IN (SELECT id_cancha FROM tmp_ac_courts);
DELETE FROM locales_deportivos
WHERE id_local IN (SELECT id_local FROM tmp_ac_venues);

-- Elimina solo cuentas cuyo único rol era ADMIN_CANCHA y que ya no estén
-- referenciadas por ningún otro módulo. Si no cumplen esto, quedan intactas.
DELETE u FROM usuarios u
JOIN tmp_ac_users x ON x.id_usuario = u.id_usuario
WHERE (SELECT COUNT(*) FROM usuario_roles ur WHERE ur.id_usuario = u.id_usuario) = 1
  AND NOT EXISTS (SELECT 1 FROM equipos e WHERE e.id_capitan = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM miembros_equipo m WHERE m.id_usuario = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM mensajes_chat_equipo m WHERE m.id_remitente = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM perfiles_jugador p WHERE p.id_usuario = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM cartas_fifa c WHERE c.id_usuario = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM perfiles_arbitro a WHERE a.id_arbitro = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM reservas_cancha r WHERE r.id_usuario_reserva = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM torneos t WHERE t.id_organizador = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM partidos p WHERE p.id_creador = u.id_usuario OR p.id_jugador_mvp = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM eventos_partido e WHERE e.id_jugador_principal = u.id_usuario OR e.id_jugador_secundario = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM resenas_post_partido r WHERE r.id_evaluador = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM retos_apuestas a WHERE a.id_creador = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM participantes_apuesta a WHERE a.id_usuario = u.id_usuario)
  AND NOT EXISTS (SELECT 1 FROM transacciones_pago p WHERE p.id_usuario = u.id_usuario);

COMMIT;

-- Verificación posterior: no deberían quedar sedes/canchas del rol ADMIN_CANCHA.
SELECT COUNT(*) AS sedes_ADMIN_CANCHA_restantes
FROM locales_deportivos l
JOIN usuario_roles ur ON ur.id_usuario = l.id_propietario
JOIN roles r ON r.id_rol = ur.id_rol AND r.nombre = 'ADMIN_CANCHA';

SELECT COUNT(*) AS canchas_ADMIN_CANCHA_restantes
FROM canchas c
JOIN locales_deportivos l ON l.id_local = c.id_local
JOIN usuario_roles ur ON ur.id_usuario = l.id_propietario
JOIN roles r ON r.id_rol = ur.id_rol AND r.nombre = 'ADMIN_CANCHA';

SELECT COUNT(DISTINCT u.id_usuario) AS cuentas_ADMIN_CANCHA_que_aun_existen
FROM tmp_ac_users x
JOIN usuarios u ON u.id_usuario = x.id_usuario
JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
JOIN roles r ON r.id_rol = ur.id_rol AND r.nombre = 'ADMIN_CANCHA';
