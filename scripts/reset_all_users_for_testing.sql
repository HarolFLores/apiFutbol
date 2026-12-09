-- BORRA TODAS LAS CUENTAS Y LOS DATOS DE LA APP PARA REINICIAR LAS PRUEBAS.
-- Conserva únicamente el catálogo de roles (tabla `roles`).
-- MySQL 8. Ejecuta primero la sección VISTA PREVIA y confirma la base seleccionada.
-- Luego ejecuta desde START TRANSACTION hasta COMMIT como un solo script.
-- Si una sentencia falla antes de COMMIT, detén el script y ejecuta ROLLBACK.

-- VISTA PREVIA (solo lectura)
SELECT 'usuarios' AS tabla, COUNT(*) AS filas FROM usuarios
UNION ALL SELECT 'sedes', COUNT(*) FROM locales_deportivos
UNION ALL SELECT 'canchas', COUNT(*) FROM canchas
UNION ALL SELECT 'reservas', COUNT(*) FROM reservas_cancha
UNION ALL SELECT 'torneos', COUNT(*) FROM torneos
UNION ALL SELECT 'equipos', COUNT(*) FROM equipos
UNION ALL SELECT 'partidos', COUNT(*) FROM partidos
UNION ALL SELECT 'pagos', COUNT(*) FROM transacciones_pago;

SELECT r.nombre AS rol, COUNT(DISTINCT ur.id_usuario) AS cuentas
FROM roles r
LEFT JOIN usuario_roles ur ON ur.id_rol = r.id_rol
GROUP BY r.id_rol, r.nombre
ORDER BY r.nombre;

-- BORRADO TOTAL DE CUENTAS Y DATOS DEPENDIENTES
START TRANSACTION;

DELETE FROM participantes_apuesta;
DELETE FROM retos_apuestas;

DELETE FROM designaciones_arbitro;
DELETE FROM actas_partido;
DELETE FROM eventos_partido;
DELETE FROM resenas_post_partido;
DELETE FROM partidos;

DELETE FROM torneo_recompensas;
DELETE FROM tabla_posiciones_torneo;
DELETE FROM inscripciones_torneo;
DELETE FROM torneos;

DELETE FROM reservas_cancha;
DELETE FROM turnos_cancha;
DELETE FROM canchas;
DELETE FROM locales_deportivos;

DELETE FROM disponibilidad_arbitro;
DELETE FROM perfiles_arbitro;

DELETE FROM mensajes_chat_equipo;
DELETE FROM miembros_equipo;
DELETE FROM equipos;

DELETE FROM cartas_fifa;
DELETE FROM perfiles_jugador;
DELETE FROM notificaciones;
DELETE FROM transacciones_pago;
DELETE FROM sesiones_usuario;
DELETE FROM verificaciones_usuario;

DELETE FROM usuario_roles;
DELETE FROM usuarios;

COMMIT;

-- Verificación: usuarios y datos operativos en cero; roles permanecen.
SELECT COUNT(*) AS usuarios_restantes FROM usuarios;
SELECT COUNT(*) AS roles_conservados FROM roles;
SELECT COUNT(*) AS sedes_restantes FROM locales_deportivos;
SELECT COUNT(*) AS equipos_restantes FROM equipos;
SELECT COUNT(*) AS torneos_restantes FROM torneos;
