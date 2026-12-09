-- SOLO LECTURA: revisa qué datos pertenecen a cuentas con el rol ADMIN_CANCHA.
-- Selecciona primero en DBeaver la base correcta de AWS (no ejecutes USE si no estás seguro).

WITH admin_users AS (
    SELECT DISTINCT ur.id_usuario
    FROM usuario_roles ur
    JOIN roles r ON r.id_rol = ur.id_rol
    WHERE r.nombre = 'ADMIN_CANCHA'
),
owner_venues AS (
    SELECT l.id_local
    FROM locales_deportivos l
    JOIN admin_users a ON a.id_usuario = l.id_propietario
),
owner_courts AS (
    SELECT c.id_cancha
    FROM canchas c
    JOIN owner_venues l ON l.id_local = c.id_local
),
owner_reservations AS (
    SELECT rc.id_reserva
    FROM reservas_cancha rc
    JOIN owner_courts c ON c.id_cancha = rc.id_cancha
),
owner_tournaments AS (
    SELECT DISTINCT t.id_torneo
    FROM torneos t
    LEFT JOIN owner_venues l ON l.id_local = t.id_local
    JOIN admin_users a ON a.id_usuario = t.id_organizador OR l.id_local IS NOT NULL
),
owner_matches AS (
    SELECT p.id_partido
    FROM partidos p
    WHERE p.id_reserva IN (SELECT id_reserva FROM owner_reservations)
       OR p.id_torneo IN (SELECT id_torneo FROM owner_tournaments)
)
SELECT 'Cuentas ADMIN_CANCHA' AS categoria, COUNT(*) AS cantidad FROM admin_users
UNION ALL SELECT 'Sedes', COUNT(*) FROM owner_venues
UNION ALL SELECT 'Canchas', COUNT(*) FROM owner_courts
UNION ALL SELECT 'Reservas de esas canchas', COUNT(*) FROM owner_reservations
UNION ALL SELECT 'Torneos de esas sedes/organizadores', COUNT(*) FROM owner_tournaments
UNION ALL SELECT 'Partidos vinculados a esas reservas/torneos', COUNT(*) FROM owner_matches
UNION ALL SELECT 'Inscripciones de esos torneos', COUNT(*)
    FROM inscripciones_torneo i JOIN owner_tournaments t ON t.id_torneo = i.id_torneo;

-- Revisa las cuentas y sedes concretas que se alcanzarían:
SELECT u.id_usuario, u.nombres, u.apellidos, u.email,
       COUNT(DISTINCT l.id_local) AS sedes
FROM usuarios u
JOIN usuario_roles ur ON ur.id_usuario = u.id_usuario
JOIN roles r ON r.id_rol = ur.id_rol AND r.nombre = 'ADMIN_CANCHA'
LEFT JOIN locales_deportivos l ON l.id_propietario = u.id_usuario
GROUP BY u.id_usuario, u.nombres, u.apellidos, u.email
ORDER BY u.id_usuario;
