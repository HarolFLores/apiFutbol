# API Futbol

API REST en Java 21 y Spring Boot para las 26 tablas de `baseDatos.txt`.
Se mantiene la estructura `entity → repository → service → service/impl → controller`,
con propiedades Java y JSON en camelCase. Los nombres de tablas y columnas JPA
coinciden con el script SQL en snake_case.

## Ejecutar con la base del script

Requisitos: Java 21 y MySQL 8.0.16 o superior (por las restricciones CHECK).

1. En una instancia de desarrollo, ejecutar el script:

   ```bash
   mysql -u root -p < baseDatos.txt
   ```

   El script crea `bd_futbulero`. Ejecutarlo sobre una instancia nueva: los
   `CREATE TABLE` no tienen `IF NOT EXISTS`.

2. Configurar la conexión y ejecutar con el perfil `local`:

   ```bash
   export DATABASE_USERNAME=root
   export DATABASE_PASSWORD='tuPasswordLocal'
   export DATABASE_URL='jdbc:mysql://localhost:3306/bd_futbulero?serverTimezone=America/Lima'
   ./gradlew bootRun --args='--spring.profiles.active=local'
   ```

   La API escucha en `http://localhost:8090`. El perfil `local` valida el esquema
   existente; no modifica las tablas. La configuración original del perfil por
   defecto permanece en `application.properties`.

La API usa el prefijo `/api`, por lo que el login está en
`POST http://localhost:8090/api/auth/login`. Crea una clave de al menos 32 bytes
aleatorios y pásala en `JWT_SECRET_BASE64`; no reutilices la clave de ejemplo del
perfil local en producción:

```bash
export JWT_SECRET_BASE64="$(openssl rand -base64 48)"
```

Configura `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` y
`AUTH_EMAIL_FROM` para habilitar el correo. Sin SMTP, registro y login fallan
cerrados con HTTP 503. El código vence en 10 minutos, tiene hasta cinco intentos
y solo se guarda su hash.

- `POST /api/auth/register`: `{ "nombre": "Nombre Apellido", "email": "...", "telefono": "...", "dni": "...", "password": "...", "password_confirmation": "..." }`. Siempre solicita `JUGADOR_LIBRE`; ignora cualquier rol enviado por el cliente.
- `POST /api/auth/verify-email` y `POST /api/auth/verify-login`: `{ "email": "...", "code": "123456" }`. Al verificar, devuelve tokens.
- `POST /api/auth/login`: `{ "email": "...", "password": "..." }`; verifica contraseña y correo, luego envía el código.
- `POST /api/auth/refresh`: `{ "refresh_token": "..." }`; rota el refresh token y devuelve uno nuevo.
- `POST /api/auth/logout`: requiere Bearer y `{ "refresh_token": "..." }`; revoca la sesión.
- `GET /api/auth/me`: requiere Bearer y devuelve la cuenta y roles actuales.

El token de acceso dura 15 minutos; el refresh es revocable y dura hasta siete
días. `manual_auth_migration.sql` aplica las columnas y tablas nuevas a una base
ya creada. En una base nueva, ejecuta `baseDatos.txt` actualizado. El contrato
de verificación y `refresh_token` requiere adaptar `AuthApiService.kt` y
`AuthModels.kt` de la app Android antes de probar el flujo completo. Al cerrar
sesión, el refresh queda revocado; un access token previo puede usarse hasta que
venza (15 minutos como máximo). Si se vuelve a presentar un refresh ya rotado, se
revocan las sesiones activas de esa cuenta. La primera cuenta `SUPERADMIN` debe
provisionarse manualmente por el operador de la base.

## Probar los endpoints

Ver [API REST](docs/API.md) para las rutas, consultas por relación y ejemplos JSON.
Las relaciones se envían como objetos que contienen el identificador, por ejemplo:

```json
{
  "local": { "idLocal": 1 },
  "nombreCancha": "Cancha 1",
  "modalidad": "FUTBOL_7",
  "precioBaseHora": 80.00
}
```

En los listados paginados, `offset` es el **número de página**, comenzando en 0,
y `limit` es la cantidad de elementos por página, siguiendo la API original.
Los `PUT` reciben los datos completos editables del recurso. Los identificadores
y las fechas de creación de los módulos nuevos se conservan al actualizar.

## Pruebas con MySQL

Las pruebas usan exclusivamente el perfil `test`, configurado para una base
local separada. Inicializar esa base con `baseDatos.txt` y ejecutar:

```bash
export TEST_DATABASE_URL='jdbc:mysql://127.0.0.1:33079/bd_futbulero?serverTimezone=America/Lima'
export TEST_DATABASE_USERNAME=root
export TEST_DATABASE_PASSWORD='tuPasswordDePruebas'
./gradlew test
```

`ApiRestIntegrationTests` comprueba las 26 entidades contra el esquema real,
creación, consultas, actualizaciones y eliminación de recursos, filtros por
relación, claves compartidas y compuestas, y el cálculo de `diferenciaGoles`.
Los datos del recorrido se revierten al finalizar mediante una transacción.

## Alcance de esta etapa

Se implementa el mantenimiento REST de las tablas del script. Los campos de
pagos, apuestas, resultados y rankings se pueden registrar y consultar; todavía
no ejecutan cobros reales ni calculan automáticamente premios, tablas de
posiciones o estadísticas a partir de los eventos de un partido.

La autenticación, permisos por usuario/rol, validaciones generales y manejo
uniforme de errores quedan para la siguiente etapa acordada. La API actual
mantiene las rutas públicas y el CORS del proyecto original.
