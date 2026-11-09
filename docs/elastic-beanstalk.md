# Configurar códigos de correo en Elastic Beanstalk

El registro y el inicio de sesión envían un código de seis dígitos por correo. La API lee el SMTP desde variables de entorno; sin ellas responde `503` y no completa la verificación.

En Elastic Beanstalk abre **Appfutbol-env → Configuration → Environment properties → Edit** y agrega:

| Variable | Valor |
| --- | --- |
| `SMTP_HOST` | `smtp-relay.brevo.com` |
| `SMTP_PORT` | `2525` |
| `SMTP_USERNAME` | Login SMTP mostrado en Brevo |
| `SMTP_PASSWORD` | Clave SMTP generada en Brevo (no la API key) |
| `SMTP_FROM` | Dirección remitente verificada en Brevo |
| `SMTP_AUTH` | `true` |
| `SMTP_STARTTLS` | `true` |

Guarda los cambios y espera que Elastic Beanstalk termine de aplicar la configuración. No pegues las credenciales en el código ni en el chat.

La API ya tiene los endpoints `/api/auth/register`, `/api/auth/verify-email`, `/api/auth/login` y `/api/auth/verify-login`. El registro asigna el rol elegido entre Jugador Libre, Administrador de Cancha y Árbitro y guarda la ficha correspondiente. Capitán y Jugador con Equipo se obtienen mediante la gestión de equipos; Invitado no requiere una cuenta. Los perfiles de árbitro se crean inicialmente con `verificadoCodar=false`.

El proyecto Android para depuración usa la URL HTTP de Elastic Beanstalk y permite cleartext para esa compilación. La salida de release también tiene cleartext habilitado solo por el periodo temporal de pruebas solicitado; vuelve a desactivarlo cuando la API sirva HTTPS.
