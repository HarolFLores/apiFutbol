# API REST

Base URL: `http://localhost:8090/api`. Las rutas de las tablas se anexan a este prefijo.

## Tablas y rutas

| Tabla SQL | Entidad Java | Ruta base |
| --- | --- | --- |
| `roles` | `Rol` | `/roles` |
| `usuarios` | `Usuario` | `/usuario` |
| `usuario_roles` | `UsuarioRol` | `/usuario-roles` |
| `perfiles_jugador` | `PerfilJugador` | `/perfiles-jugador` |
| `cartas_fifa` | `CartaFifa` | `/cartas-fifa` |
| `equipos` | `Equipo` | `/equipos` |
| `miembros_equipo` | `MiembroEquipo` | `/miembros-equipo` |
| `mensajes_chat_equipo` | `MensajeChatEquipo` | `/mensajes-chat` |
| `locales_deportivos` | `LocalDeportivo` | `/locales-deportivos` |
| `canchas` | `Cancha` | `/canchas` |
| `turnos_cancha` | `TurnoCancha` | `/turnos-cancha` |
| `reservas_cancha` | `ReservaCancha` | `/reservas-cancha` |
| `perfiles_arbitro` | `PerfilArbitro` | `/perfiles-arbitro` |
| `disponibilidad_arbitro` | `DisponibilidadArbitro` | `/disponibilidad-arbitro` |
| `torneos` | `Torneo` | `/torneos` |
| `inscripciones_torneo` | `InscripcionTorneo` | `/inscripciones-torneo` |
| `tabla_posiciones_torneo` | `TablaPosicionTorneo` | `/tabla-posiciones-torneo` |
| `partidos` | `Partido` | `/partidos` |
| `designaciones_arbitro` | `DesignacionArbitro` | `/designaciones-arbitro` |
| `eventos_partido` | `EventoPartido` | `/eventos-partido` |
| `actas_partido` | `ActaPartido` | `/actas-partido` |
| `resenas_post_partido` | `ResenaPostPartido` | `/resenas-post-partido` |
| `retos_apuestas` | `RetoApuesta` | `/retos-apuestas` |
| `participantes_apuesta` | `ParticipanteApuesta` | `/participantes-apuesta` |
| `transacciones_pago` | `TransaccionPago` | `/transacciones-pago` |
| `notificaciones` | `Notificacion` | `/notificaciones` |

## Operaciones

Los 18 módulos nuevos tienen las siguientes operaciones:

| Método | Ruta | Operación |
| --- | --- | --- |
| GET | `/recurso?offset=0&limit=10` | Listar por páginas |
| GET | `/recurso/{id}` | Consultar por ID |
| POST | `/recurso` | Crear (201) |
| PUT | `/recurso/{id}` | Actualizar (200) |
| DELETE | `/recurso/{id}` | Eliminar (204) |

`tabla-posiciones-torneo` usa `/{idTorneo}/{idEquipo}` en lugar de `/{id}`.
`perfiles-arbitro/{id}` utiliza el ID del usuario; se crea indicando `usuario.idUsuario`.
`diferenciaGoles` es una columna calculada por MySQL; no se envía al crear ni actualizar.

Los listados devuelven un objeto `Page` con `content`, `totalElements` y
`totalPages`. `offset` es el número de página, no el desplazamiento de filas.

Los campos ENUM usan exactamente los valores en mayúsculas del script.
Las fechas usan `yyyy-MM-dd`, las horas `HH:mm:ss` y las fechas con hora
`yyyy-MM-ddTHH:mm:ss`. Los importes son números decimales.

## Consultas por relación

Además del GET general, los módulos nuevos permiten filtrar por las relaciones siguientes:

| Ruta base | Filtros GET adicionales |
| --- | --- |
| `/locales-deportivos` | `/propietario/{idPropietario}` |
| `/canchas` | `/local/{idLocal}` |
| `/turnos-cancha` | `/cancha/{idCancha}` |
| `/reservas-cancha` | `/cancha/{idCancha}`, `/usuario-reserva/{idUsuarioReserva}` |
| `/perfiles-arbitro` | `/usuario/{idArbitro}` |
| `/disponibilidad-arbitro` | `/arbitro/{idArbitro}` |
| `/torneos` | `/local/{idLocal}`, `/organizador/{idOrganizador}` |
| `/inscripciones-torneo` | `/torneo/{idTorneo}`, `/equipo/{idEquipo}` |
| `/tabla-posiciones-torneo` | `/torneo/{idTorneo}`, `/equipo/{idEquipo}` |
| `/partidos` | `/creador/{idCreador}`, `/equipo-local/{idEquipoLocal}`, `/equipo-visitante/{idEquipoVisitante}`, `/reserva/{idReserva}`, `/torneo/{idTorneo}`, `/arbitro/{idArbitro}`, `/jugador-mvp/{idJugadorMvp}` |
| `/designaciones-arbitro` | `/partido/{idPartido}`, `/arbitro/{idArbitro}` |
| `/eventos-partido` | `/partido/{idPartido}`, `/equipo/{idEquipo}`, `/jugador-principal/{idJugadorPrincipal}`, `/jugador-secundario/{idJugadorSecundario}` |
| `/actas-partido` | `/partido/{idPartido}`, `/arbitro/{idArbitro}`, `/walkover-equipo/{walkoverEquipoId}` |
| `/resenas-post-partido` | `/partido/{idPartido}`, `/evaluador/{idEvaluador}`, `/arbitro-evaluado/{idArbitroEvaluado}`, `/cancha-evaluada/{idCanchaEvaluada}`, `/equipo-rival-evaluado/{idEquipoRivalEvaluado}` |
| `/retos-apuestas` | `/partido/{idPartido}`, `/creador/{idCreador}` |
| `/participantes-apuesta` | `/apuesta/{idApuesta}`, `/usuario/{idUsuario}` |
| `/transacciones-pago` | `/usuario/{idUsuario}` |
| `/notificaciones` | `/usuario-destino/{idUsuarioDestino}` |

Los filtros reciben también `offset` y `limit`. Por ejemplo:
`GET /reservas-cancha/cancha/1?offset=0&limit=10`.

## Módulos existentes

Se conservan sus rutas originales:

- `/usuario`: GET paginado con `search`, GET por ID, POST, PUT y DELETE (borrado lógico). El POST crea una carta FIFA inicial.
- `/roles`: GET de lista completa, GET por ID, POST, PUT y DELETE.
- `/usuario-roles`: POST para asignar; GET `/usuario/{idUsuario}` para listar; DELETE `/usuario/{idUsuario}/rol/{idRol}` para quitar.
- `/perfiles-jugador`: POST; GET y PUT `/{idUsuario}`; DELETE `/{idUsuario}`; GET `/ranking` paginado.
- `/cartas-fifa`: CRUD y GET `/usuario/{idUsuario}`.
- `/equipos`: CRUD y listado paginado con `search`.
- `/miembros-equipo`: POST; GET, PUT y DELETE `/{id}`; GET `/equipo/{idEquipo}`; PATCH `/{id}/coordenadas?coordX=0.4&coordY=0.6`.
- `/mensajes-chat`: POST; GET, PUT y DELETE `/{id}`; GET `/equipo/{idEquipo}` paginado.

Las propiedades de equipo y miembro se llaman `abreviatura` y `rolEnEquipo`,
respectivamente, conforme a los campos del script. `fotoPerfil` en Java/JSON
corresponde a `foto_perfil_url` en SQL. Las contraseñas y tokens de recuperación
se aceptan como entrada, pero no se incluyen en las respuestas JSON.

## Ejemplos de creación

Reemplazar los IDs de ejemplo por los que devuelva cada POST. Crear primero
los recursos referenciados: usuarios → equipos/locales → canchas/árbitros/torneos
→ reservas/inscripciones/posiciones → partidos → eventos/actas/reseñas/apuestas
→ participantes/pagos/notificaciones.

Los ejemplos incluyen campos opcionales para mostrar cómo enviar relaciones.
Se pueden omitir los opcionales y los campos que tienen valor predeterminado.

El usuario recibe `passwordHash` según el contrato actual; el flujo de registro
y codificación de contraseñas se revisará en la siguiente etapa.

### POST /roles

```json
{
  "nombre": "test"
}
```

### POST /usuario

```json
{
  "nombres": "Jugador",
  "apellidos": "Prueba",
  "dni": "12345678",
  "email": "api-test@example.test",
  "telefono": "999999999",
  "passwordHash": "hashDePrueba",
  "tokenRecuperacion": "test",
  "fotoPerfil": "test"
}
```

### POST /usuario-roles

```json
{
  "usuario": {
    "idUsuario": 1
  },
  "rol": {
    "idRol": 1
  }
}
```

### POST /perfiles-jugador

```json
{
  "apodo": "test",
  "posicionPrincipal": "POR",
  "alturaCm": 1,
  "pesoKg": 50,
  "fechaNacimiento": "2026-11-10",
  "usuario": {
    "idUsuario": 1
  }
}
```

### POST /cartas-fifa

El POST de usuario ya crea una carta. Usar este POST únicamente si el usuario no tiene una.

```json
{
  "usuario": {
    "idUsuario": 1
  },
  "mediaOvr": 60,
  "ritmoPac": 60,
  "tiroSho": 60,
  "pasePas": 60,
  "regateDri": 60,
  "defensaDef": 60,
  "fisicoPhy": 60
}
```

### POST /equipos

```json
{
  "nombre": "test",
  "abreviatura": "TEST",
  "escudoUrl": "https://example.test/escudo.png",
  "capitan": {
    "idUsuario": 1
  }
}
```

### POST /miembros-equipo

```json
{
  "equipo": {
    "idEquipo": 1
  },
  "usuario": {
    "idUsuario": 1
  },
  "dorsal": 10
}
```

### POST /mensajes-chat

```json
{
  "equipo": {
    "idEquipo": 1
  },
  "remitente": {
    "idUsuario": 1
  },
  "mensaje": "test",
  "adjuntoUrl": "test"
}
```

### POST /locales-deportivos

```json
{
  "propietario": {
    "idUsuario": 1
  },
  "nombreComercial": "test",
  "ruc": "test",
  "direccion": "test",
  "latitud": 50,
  "longitud": 50,
  "telefonoContacto": "test",
  "fotoPortadaUrl": "test"
}
```

### POST /canchas

```json
{
  "local": {
    "idLocal": 1
  },
  "nombreCancha": "test",
  "modalidad": "FUTBOL_5",
  "precioBaseHora": 50
}
```

### POST /turnos-cancha

```json
{
  "cancha": {
    "idCancha": 1
  },
  "diaSemana": 1,
  "horaInicio": "18:00:00",
  "horaFin": "19:00:00",
  "precioHoraTurno": 50
}
```

### POST /reservas-cancha

```json
{
  "cancha": {
    "idCancha": 1
  },
  "usuarioReserva": {
    "idUsuario": 1
  },
  "fechaReserva": "2026-11-10",
  "horaInicio": "18:00:00",
  "horaFin": "19:00:00",
  "montoTotal": 50,
  "codigoQrAcceso": "test"
}
```

### POST /perfiles-arbitro

```json
{
  "codigoCodar": "test",
  "tarifaPorPartido": 50,
  "certificadoCodarUrl": "test",
  "usuario": {
    "idUsuario": 1
  }
}
```

### POST /disponibilidad-arbitro

```json
{
  "arbitro": {
    "idArbitro": 1
  },
  "fecha": "2026-11-10",
  "horaInicio": "18:00:00",
  "horaFin": "19:00:00"
}
```

### POST /torneos

```json
{
  "local": {
    "idLocal": 1
  },
  "organizador": {
    "idUsuario": 1
  },
  "nombre": "test",
  "descripcion": "test",
  "modalidad": "FUTBOL_5",
  "maxEquipos": 1,
  "costoInscripcion": 50,
  "premioCampeon": "test",
  "fechaInicio": "2026-11-10",
  "fechaFin": "2026-11-10"
}
```

### POST /inscripciones-torneo

```json
{
  "torneo": {
    "idTorneo": 1
  },
  "equipo": {
    "idEquipo": 1
  },
  "grupo": "test"
}
```

### POST /tabla-posiciones-torneo

```json
{
  "torneo": {
    "idTorneo": 1
  },
  "equipo": {
    "idEquipo": 1
  },
  "golesFavor": 5,
  "golesContra": 2
}
```

### POST /partidos

```json
{
  "creador": {
    "idUsuario": 1
  },
  "equipoLocal": {
    "idEquipo": 1
  },
  "equipoVisitante": {
    "idEquipo": 1
  },
  "reserva": {
    "idReserva": 1
  },
  "torneo": {
    "idTorneo": 1
  },
  "arbitro": {
    "idArbitro": 1
  },
  "fechaPartido": "2026-11-10",
  "horaPartido": "18:00:00",
  "jugadorMvp": {
    "idUsuario": 1
  }
}
```

### POST /designaciones-arbitro

```json
{
  "partido": {
    "idPartido": 1
  },
  "arbitro": {
    "idArbitro": 1
  },
  "montoHonorario": 50
}
```

### POST /eventos-partido

```json
{
  "partido": {
    "idPartido": 1
  },
  "equipo": {
    "idEquipo": 1
  },
  "jugadorPrincipal": {
    "idUsuario": 1
  },
  "jugadorSecundario": {
    "idUsuario": 1
  },
  "tipoEvento": "GOL",
  "minuto": 1,
  "observacion": "test"
}
```

### POST /actas-partido

```json
{
  "partido": {
    "idPartido": 1
  },
  "arbitro": {
    "idArbitro": 1
  },
  "golesLocalOficial": 1,
  "golesVisitanteOficial": 1,
  "incidencias": "test",
  "walkoverEquipo": {
    "idEquipo": 1
  }
}
```

### POST /resenas-post-partido

```json
{
  "partido": {
    "idPartido": 1
  },
  "evaluador": {
    "idUsuario": 1
  },
  "arbitroEvaluado": {
    "idArbitro": 1
  },
  "canchaEvaluada": {
    "idCancha": 1
  },
  "equipoRivalEvaluado": {
    "idEquipo": 1
  },
  "puntuacion": 1,
  "comentario": "test"
}
```

### POST /retos-apuestas

```json
{
  "partido": {
    "idPartido": 1
  },
  "creador": {
    "idUsuario": 1
  },
  "modalidadApuesta": "POZO_EQUIPO_VS_EQUIPO",
  "montoEntrada": 50,
  "pronosticoGanador": "LOCAL"
}
```

### POST /participantes-apuesta

```json
{
  "apuesta": {
    "idApuesta": 1
  },
  "usuario": {
    "idUsuario": 1
  },
  "eleccion": "LOCAL",
  "montoApostado": 50
}
```

### POST /transacciones-pago

```json
{
  "usuario": {
    "idUsuario": 1
  },
  "concepto": "RESERVA_CANCHA",
  "idReferencia": 1,
  "monto": 50,
  "metodoPago": "YAPE",
  "codigoOperacionPasarela": "test",
  "comprobanteImgUrl": "test"
}
```

### POST /notificaciones

```json
{
  "usuarioDestino": {
    "idUsuario": 1
  },
  "titulo": "test",
  "cuerpo": "test",
  "tipoNotificacion": "RETO_RECIBIDO",
  "rutaNavegacion": "test"
}
```

## Campos y reglas del esquema

Los tipos, valores ENUM, valores predeterminados, restricciones UNIQUE y
relaciones corresponden a `baseDatos.txt`. Los identificadores autogenerados
se omiten en los POST. `idReferencia` en transacciones es un ID polimórfico,
tal como lo define el script; no tiene una FK a una única tabla.

Los borrados respetan las FK del script: algunas relaciones eliminan sus
dependientes mediante CASCADE y otras impiden eliminar el registro referenciado.
La validación HTTP y las reglas de negocio adicionales se abordarán en la
siguiente etapa.

## Autenticación

Todas las rutas usan el prefijo `/api`. En producción configura
`JWT_SECRET_BASE64` (al menos 32 bytes aleatorios codificados en Base64) y el
SMTP indicado en el README. Sin SMTP el registro y login fallan cerrados.

| Método y ruta | Función |
| --- | --- |
| POST `/api/auth/register` | Crea cuenta `JUGADOR_LIBRE` y envía verificación. |
| POST `/api/auth/verify-email` | Verifica registro con `{ "email": "...", "code": "123456" }`; devuelve access y refresh token. |
| POST `/api/auth/login` | Valida correo y contraseña, envía código para iniciar sesión. |
| POST `/api/auth/verify-login` | Verifica el código de login; devuelve tokens. |
| POST `/api/auth/refresh` | Recibe `{ "refresh_token": "..." }`, rota la sesión y devuelve tokens nuevos. |
| POST `/api/auth/logout` | Requiere Bearer y refresh token; revoca esa sesión. |
| GET `/api/auth/me` | Requiere Bearer y devuelve cuenta y roles actuales. |

Los endpoints de auth devuelven `{ "success": true, "message": "...", "data": ... }`.
Los envíos de códigos están limitados a una solicitud por minuto por usuario;
los códigos vencen en diez minutos y admiten cinco intentos. El registro ignora
cualquier rol pedido por el cliente y asigna `JUGADOR_LIBRE`.
