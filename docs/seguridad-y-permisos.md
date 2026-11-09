# Borrador de seguridad y permisos de ChocoFulbo

Este documento fija una primera propuesta para revisar antes de cambiar el acceso
de los endpoints. Los permisos se validarán en la API para cada petición; ocultar
una pantalla en Android no autoriza una operación.

## Roles

Una cuenta puede tener más de un rol. `INVITADO` es una sesión anónima y no se
asigna como rol persistente de una cuenta. Los nombres de rol de la base deben
coincidir con estos códigos:

| Código | Acceso propuesto |
| --- | --- |
| `JUGADOR_LIBRE` | Buscar y postularse a partidos, reservar o pagar su participación, mantener su perfil y participar en retos/apuestas habilitados. |
| `JUGADOR_CON_EQUIPO` | Funciones de jugador libre, más lectura del equipo al que pertenece y uso del chat/pizarra según su membresía. |
| `CAPITAN` | Funciones de jugador, más creación y gestión de sus propios equipos, convocatorias, alineación e inscripción de esos equipos a torneos. |
| `ARBITRO` | Perfil y disponibilidad propios, consulta de designaciones propias, registro de eventos y actas de partidos asignados, y consulta de sus honorarios. Puede coexistir con un rol de jugador. |
| `ADMIN_CANCHA` | Gestión de sus locales, canchas, turnos, reservas, tarifas y pagos asociados a sus locales. No puede gestionar sedes de otro propietario. |
| `SUPERADMIN` | Administración global, incluida la asignación de roles. No se ofrecerá esta facultad en el registro público. |
| Invitado | Lectura de cartelera, fixtures/rankings públicos y datos públicos de locales/canchas. Sin chat, reservas, inscripciones, apuestas ni escritura. |

## Acceso por módulo de la API

En general, los GET de datos públicos permiten invitado. Los GET privados requieren
sesión y comprobación de pertenencia; POST/PUT/PATCH/DELETE requieren rol y
comprobación de propiedad. `SUPERADMIN` puede administrar todos los registros.

| Rutas existentes | Lectura | Escritura propuesta |
| --- | --- | --- |
| `/partidos`, `/eventos-partido`, `/tabla-posiciones-torneo`, `/torneos` | Invitado para cartelera, fixtures y resultados públicos; otros filtros requieren sesión si revelan datos privados. | Capitán crea/gestiona retos y partidos propios; árbitro registra eventos solo en partidos asignados; organizador gestiona sus torneos. |
| `/locales-deportivos`, `/canchas`, `/turnos-cancha` | Invitado puede consultar oferta pública y tarifas referenciales. | `ADMIN_CANCHA`, limitado a locales propios; turnos/canchas deben pertenecer a uno de ellos. |
| `/reservas-cancha`, `/transacciones-pago` | Usuario consulta únicamente sus reservas/pagos; administrador consulta los ligados a sus locales. | Jugador reserva/paga; administrador valida comprobantes de reservas de sus locales. |
| `/equipos`, `/miembros-equipo`, `/mensajes-chat` | Equipos públicos según pantalla; plantel, pizarra y chat requieren membresía. | Capitán administra sus equipos y membresías; miembros escriben en el chat de su equipo. |
| `/perfiles-jugador`, `/cartas-fifa`, `/resenas-post-partido` | Perfil/ranking público según pantalla; datos privados solo para titulares autorizados. | Titular edita su perfil; reseñas solo por participantes autorizados después de un partido. |
| `/perfiles-arbitro`, `/disponibilidad-arbitro`, `/designaciones-arbitro`, `/actas-partido` | Directorio público; agenda y honorarios solo para el árbitro titular y actores pertinentes. | Árbitro edita perfil/disponibilidad propios y registra actas de sus partidos asignados. Capitanes autorizados pueden solicitar designaciones. |
| `/retos-apuestas`, `/participantes-apuesta` | Retos abiertos visibles según reglas del producto; participación e historial privados. | Jugadores autenticados participan; solo el creador gestiona el reto y el servidor controla su cierre. |
| `/notificaciones` | Solo el usuario destinatario. | El sistema crea notificaciones; el destinatario solo puede marcarlas como leídas. |
| `/usuario`, `/roles`, `/usuario-roles` | `/usuario` solo el titular, salvo administración explícita. | Registro crea cuenta verificada con rol permitido; cambios de datos, rol y estado se restringen. `/roles` y asignación de roles son solo `SUPERADMIN`. |

## Reglas de autorización que aplican a todas las rutas

- El servidor obtiene el usuario y los roles de un token válido; nunca confía en un
  `idUsuario`, rol, propietario, capitán o creador enviado por el cliente.
- La autorización comprueba propiedad y contexto además del rol: ser `CAPITAN` no
  permite editar cualquier equipo; ser `ARBITRO` no permite editar cualquier acta.
- Doble rol significa combinar capacidades de los roles asignados, conservando las
  comprobaciones de titularidad para cada recurso.
- Los invitados reciben solo respuestas públicas. No se crea un rol de cuenta
  llamado `INVITADO` ni se permite usar un token ficticio como `guest_token`.
- Respuestas de usuario nunca incluyen hash de contraseña, códigos de verificación
  ni secretos de sesión.

## Autenticación: propuesta inicial

- Registro: validar correo y DNI únicos (el teléfono no es único en el esquema
  actual); enviar un código de un solo uso
  por correo; crear y asignar el rol público permitido únicamente después de validar
  el código. El cliente Android actualmente no envía el rol elegido al registro y
  habrá que adaptar esa petición.
- Contraseña: almacenar un hash BCrypt/Argon2 generado por el servidor; nunca
  guardar ni comparar contraseñas en texto plano.
- Inicio: correo y contraseña correctos, cuenta activa y verificación de correo
  vigente. Emitir token de acceso breve y sesión/token de renovación revocable con
  duración objetivo de siete días.
- Cierre de sesión: revocar la sesión de renovación del servidor y borrar ambos
  tokens del almacenamiento seguro de Android. Al iniciar sesión otra vez, pedir
  una verificación de correo como indicó el dueño del producto.
- Renovación: aceptar una sola vez el token de renovación vigente, rotarlo y
  detectar reutilización del token anterior. El token de acceso no se valida contra
  un único valor almacenado; se valida criptográficamente y se puede revocar la
  sesión mediante la renovación almacenada.

## Límites que faltan en el modelo actual

El script contiene roles y relaciones usuario-rol, pero no define locales
propietarios con alcance suficiente para autorizar hijos sin consultar sus
relaciones. La API tendrá que comprobar esas relaciones con consultas de base de
datos. El registro público no puede permitir asignar `CAPITAN`, `ARBITRO`,
`ADMIN_CANCHA` o `SUPERADMIN` libremente: la aprobación/alta de esos roles requiere
un flujo controlado.

La API Spring aún no implementa los endpoints `/api/auth/...` que espera el
cliente Android heredado. El cliente está configurado para Laravel en
`10.0.2.2:8000/api/`, mientras que Spring escucha en el puerto 8090; se debe
actualizar Retrofit y acordar los DTOs antes de probar la integración móvil.

## Asignación inicial de roles (paso 2)

Para cerrar el hueco de privilegios al registrarse, el flujo inicial queda así:

1. El registro público solo crea una cuenta con `JUGADOR_LIBRE`, después de validar
   el código enviado a su correo. El cliente no puede pedir un rol privilegiado.
2. `JUGADOR_CON_EQUIPO` se deriva de una membresía activa en `miembros_equipo`;
   la pertenencia al equipo no debe depender de un valor guardado en el teléfono.
3. `CAPITAN` se concede al usuario que figura como capitán del equipo y solo da
   permisos sobre ese equipo. Crear un equipo no da acceso a otros equipos.
4. `ARBITRO` se concede tras revisión de su perfil y credencial CODAR por un
   administrador autorizado; no basta con que el registro móvil envíe el código.
5. `ADMIN_CANCHA` se concede tras revisión del propietario y del local. Las
   operaciones siguen limitadas a locales cuyo propietario sea ese usuario.
6. `SUPERADMIN` no es un rol de la app ni se puede asignar mediante un endpoint
   público. La primera cuenta administradora se provisiona fuera del registro
   público y luego administra concesiones/revocaciones auditables.
7. `INVITADO` es anónimo y solo consulta rutas públicas; no es una cuenta ni un
   rol almacenado.

El formulario Android permite elegir `JUGADOR_LIBRE`, `CAPITAN`, `ARBITRO` y
`ADMIN_CANCHA`, pero hoy solo persiste esa elección localmente. Hasta que se
conecte el alta de roles con el servidor, los controles de pantalla no otorgan
permisos: los roles que requieren revisión quedan pendientes de aprobación y el
servidor calcula la condición de capitán a partir de la relación del equipo.

## Ciclo de correo y sesión (paso 2)

- El usuario verifica su correo al completar el registro. El código es de un solo
  uso, vence pronto, se limita la cantidad de intentos y se guarda como hash.
- Un inicio de sesión de contraseña se considera un inicio nuevo después de cerrar
  sesión; exige repetir la verificación por correo. La API envía un segundo código
  y solo emite la sesión si ese código se valida.
- Mientras la sesión siga abierta, Android conserva un token de acceso breve y un
  token de renovación seguro. La renovación dura como máximo siete días, rota cada
  vez que se usa y se revoca en el servidor al cerrar sesión. Volver a abrir la app
  con una sesión vigente no debe pedir un nuevo código hasta que expire o se cierre.
- El envío de códigos necesita SMTP configurado por variables de entorno. Sin un
  proveedor de correo configurado, registro e inicio quedan en modo cerrado y no
  se deben aceptar códigos falsos ni imprimirlos en logs.
- El código implementado vence en 10 minutos, admite hasta cinco intentos y se
  limita a una emisión por minuto y usuario. El hash se guarda en la base, nunca
  el código original.
- La cuenta queda creada como no verificada durante el registro; al completar
  `verify-email` recibe su primera sesión. `login` envía un código y requiere
  `verify-login` en cada inicio nuevo.
- Los access tokens JWT duran 15 minutos. El refresh aleatorio se conserva solo
  como hash en `sesiones_usuario`, vence en siete días y se rota al renovarse.
  Cerrar sesión revoca el refresh; el access token vigente puede durar hasta
  15 minutos más.
- El código implementado vence en 10 minutos, admite hasta cinco intentos y se
  limita a una emisión por minuto y usuario. El hash se guarda en la base, nunca
  el código original.
- La cuenta queda creada como no verificada durante el registro; al completar
  `verify-email` recibe su primera sesión. `login` envía un código y requiere
  `verify-login` en cada inicio nuevo.
- Los access tokens JWT duran 15 minutos. El refresh aleatorio se conserva solo
  como hash en `sesiones_usuario`, vence en siete días y se rota al renovarse.
  Cerrar sesión revoca el refresh; el access token vigente puede durar hasta
  15 minutos más.
- Android debe dejar de usar el token de demostración, guardar la sesión en
  almacenamiento cifrado del dispositivo y desactivar el registro HTTP de cuerpos
  que pueda contener contraseñas, códigos o tokens.
