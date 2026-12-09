package com.example.apifutbol.auth;

import com.example.apifutbol.entity.*;
import com.example.apifutbol.repository.*;
import com.example.apifutbol.service.MediaStorageService;
import com.example.apifutbol.service.CanchaInventoryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.util.HtmlUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UsuarioRepository usuarioRepository;
    private final UsuarioRolRepository usuarioRolRepository;
    private final RolRepository rolRepository;
    private final PerfilJugadorRepository perfilJugadorRepository;
    private final PerfilArbitroRepository perfilArbitroRepository;
    private final LocalDeportivoRepository localDeportivoRepository;
    private final VerificacionUsuarioRepository verificacionRepository;
    private final SesionUsuarioRepository sesionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String issuer;
    private final String from;
    private final long tokenMinutes;
    private final long codeMinutes;
    private final long refreshDays;
    private final String smtpHost;
    private final MediaStorageService mediaStorageService;
    private final CanchaInventoryService canchaInventoryService;

    public AuthService(UsuarioRepository usuarioRepository, UsuarioRolRepository usuarioRolRepository,
                       RolRepository rolRepository, PerfilJugadorRepository perfilJugadorRepository,
                       PerfilArbitroRepository perfilArbitroRepository, LocalDeportivoRepository localDeportivoRepository,
                       VerificacionUsuarioRepository verificacionRepository,
                       SesionUsuarioRepository sesionRepository, PasswordEncoder passwordEncoder,
                       JwtEncoder jwtEncoder, ObjectProvider<JavaMailSender> mailSenderProvider,
                       @Value("${security.jwt.issuer}") String issuer,
                       @Value("${app.auth.email-from}") String from,
                       @Value("${security.jwt.access-token-minutes:15}") long tokenMinutes,
                       @Value("${app.auth.code-minutes:10}") long codeMinutes,
                       @Value("${app.auth.refresh-days:7}") long refreshDays,
                       @Value("${spring.mail.host:}") String smtpHost,
                       MediaStorageService mediaStorageService,
                       CanchaInventoryService canchaInventoryService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioRolRepository = usuarioRolRepository;
        this.rolRepository = rolRepository;
        this.perfilJugadorRepository = perfilJugadorRepository;
        this.perfilArbitroRepository = perfilArbitroRepository;
        this.localDeportivoRepository = localDeportivoRepository;
        this.verificacionRepository = verificacionRepository;
        this.sesionRepository = sesionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.mailSenderProvider = mailSenderProvider;
        this.issuer = issuer;
        this.from = from;
        this.tokenMinutes = tokenMinutes;
        this.codeMinutes = codeMinutes;
        this.refreshDays = refreshDays;
        this.smtpHost = smtpHost;
        this.mediaStorageService = mediaStorageService;
        this.canchaInventoryService = canchaInventoryService;
    }

    @Transactional
    public AuthDtos.PendingVerification register(AuthDtos.RegisterRequest request) {
        return register(request, null);
    }

    @Transactional
    public AuthDtos.PendingVerification register(AuthDtos.RegisterRequest request, MultipartFile venuePhoto) {
        if (request == null || blank(request.nombre()) || blank(request.email()) || blank(request.password())
                || !request.password().equals(request.passwordConfirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa los datos y confirma la contraseña.");
        }
        if (request.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 8 caracteres.");
        }
        String roleName = blank(request.rol()) ? "JUGADOR_LIBRE" : request.rol().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("JUGADOR_LIBRE", "ADMIN_CANCHA", "ARBITRO").contains(roleName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol seleccionado no se puede asignar desde el registro.");
        }
        validateRoleProfile(roleName, request);
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo registrar la cuenta con esos datos.");
        }
        String dni = blank(request.dni()) ? null : request.dni().trim();
        if (dni != null && usuarioRepository.existsByDni(dni)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo registrar la cuenta con esos datos.");
        }
        String[] nombre = request.nombre().trim().split("\\s+", 2);
        String venuePhotoKey = "ADMIN_CANCHA".equals(roleName) && venuePhoto != null && !venuePhoto.isEmpty()
                ? mediaStorageService.saveVenueCover(venuePhoto) : null;
        Usuario usuario = Usuario.builder()
                .nombres(nombre[0])
                .apellidos(nombre.length == 1 ? "Por completar" : nombre[1])
                .email(email)
                .telefono(blank(request.telefono()) ? null : request.telefono().trim())
                .dni(dni)
                .passwordHash(passwordEncoder.encode(request.password()))
                .estado(Usuario.EstadoUsuario.ACTIVO)
                .emailVerificado(false)
                .cartaFifa(CartaFifa.builder().mediaOvr(60).ritmoPac(60).tiroSho(60).pasePas(60)
                        .regateDri(60).defensaDef(60).fisicoPhy(60)
                        .tipoCarta(CartaFifa.TipoCarta.BRONCE).build())
                .build();
        CartaFifa carta = usuario.getCartaFifa();
        carta.setUsuario(usuario);
        usuario = usuarioRepository.saveAndFlush(usuario);
        Rol jugador = rolRepository.findByNombre(roleName)
                .orElseThrow(() -> new IllegalStateException("Falta cargar el rol " + roleName + " desde baseDatos.txt."));
        UsuarioRol usuarioRol = new UsuarioRol();
        usuarioRol.setUsuario(usuario);
        usuarioRol.setRol(jugador);
        usuarioRol.setId(new UsuarioRol.UsuarioRolId(usuario.getIdUsuario(), jugador.getIdRol()));
        usuarioRolRepository.save(usuarioRol);
        guardarFichaSeleccionada(roleName, request, usuario, venuePhotoKey);
        enviarCodigo(usuario, VerificacionUsuario.Proposito.REGISTRO);
        return new AuthDtos.PendingVerification(email, "REGISTRO");
    }

    private void validateRoleProfile(String roleName, AuthDtos.RegisterRequest request) {
        if ("JUGADOR_LIBRE".equals(roleName)) {
            parsePosicion(request.posicionPrincipal());
            parsePierna(request.piernaHabil());
        } else if ("ADMIN_CANCHA".equals(roleName)) {
            if (blank(request.nombreComercial()) || blank(request.direccion()) || blank(request.ruc())
                    || !request.ruc().trim().matches("\\d{11}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Para registrar una cancha ingresa nombre, dirección y RUC de 11 dígitos.");
            }
            if (request.cantidadCanchas() == null || request.cantidadCanchas() < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Indica cuántas canchas tiene la sede (mínimo 1).");
            }
            if (localDeportivoRepository.existsByRuc(request.ruc().trim())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo registrar la cuenta con esos datos.");
            }
        } else if ("ARBITRO".equals(roleName)) {
            if (blank(request.codigoCodar()) || blank(request.categoriaCodar()) || request.tarifaPorPartido() == null
                    || request.tarifaPorPartido().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Para registrar un árbitro ingresa carnet, categoría y tarifa mayor que cero.");
            }
            if (perfilArbitroRepository.existsByCodigoCodar(request.codigoCodar().trim())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pudo registrar la cuenta con esos datos.");
            }
            if (!Set.of("PRIMERA", "SEGUNDA", "ASPIRANTE", "TERCERA", "AMATEUR")
                    .contains(normalizarCategoria(request.categoriaCodar()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría CODAR no es válida.");
            }
        }
    }

    private void guardarFichaSeleccionada(String roleName, AuthDtos.RegisterRequest request, Usuario usuario,
                                           String venuePhotoKey) {
        switch (roleName) {
            case "JUGADOR_LIBRE" -> perfilJugadorRepository.save(PerfilJugador.builder()
                    .usuario(usuario)
                    .apodo(blank(request.apodo()) ? null : request.apodo().trim())
                    .posicionPrincipal(parsePosicion(request.posicionPrincipal()))
                    .piernaHabil(parsePierna(request.piernaHabil()))
                    .build());
            case "ADMIN_CANCHA" -> {
                LocalDeportivo local = localDeportivoRepository.save(LocalDeportivo.builder()
                        .propietario(usuario)
                        .nombreComercial(request.nombreComercial().trim())
                        .ruc(request.ruc().trim())
                        .direccion(request.direccion().trim())
                        .distrito(request.distrito())
                        .googleMapsUrl(request.googleMapsUrl())
                        .cantidadCanchas(request.cantidadCanchas())
                        .futbol11Habilitado(Boolean.TRUE.equals(request.futbol11Habilitado()))
                        .precioDiurno(request.precioDiurno())
                        .precioNocturno(request.precioNocturno())
                        .precioDiurnoF11(request.precioDiurnoF11())
                        .precioNocturnoF11(request.precioNocturnoF11())
                        .nombreCanchaVip(request.nombreCanchaVip())
                        .precioCanchaVip(request.precioCanchaVip())
                        .tieneEstacionamiento(Boolean.TRUE.equals(request.tieneEstacionamiento()))
                        .tieneDuchas(Boolean.TRUE.equals(request.tieneDuchas()))
                        .tieneKiosco(Boolean.TRUE.equals(request.tieneKiosco()))
                        .fotoPortadaUrl(venuePhotoKey)
                        .telefonoContacto(usuario.getTelefono())
                        .estado(LocalDeportivo.Estado.ACTIVO)
                        .build());
                canchaInventoryService.ensureConfiguredCourts(local);
            }
            case "ARBITRO" -> perfilArbitroRepository.save(PerfilArbitro.builder()
                    .usuario(usuario)
                    .codigoCodar(request.codigoCodar().trim())
                    .categoriaCodar(PerfilArbitro.CategoriaCodar.valueOf(normalizarCategoria(request.categoriaCodar())))
                    .tarifaPorPartido(request.tarifaPorPartido())
                    .verificadoCodar(false)
                    .build());
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol no soportado.");
        }
    }

    private PerfilJugador.PosicionPrincipal parsePosicion(String value) {
        if (blank(value)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona tu posición.");
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "ARQUERO", "PORTERO", "POR" -> PerfilJugador.PosicionPrincipal.POR;
            case "DEFENSA", "DEF" -> PerfilJugador.PosicionPrincipal.DEF;
            case "MEDIOCAMPISTA", "MC" -> PerfilJugador.PosicionPrincipal.MC;
            case "DELANTERO", "DEL" -> PerfilJugador.PosicionPrincipal.DEL;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La posición seleccionada no es válida.");
        };
    }

    private PerfilJugador.PiernaHabil parsePierna(String value) {
        if (blank(value)) return PerfilJugador.PiernaHabil.DERECHA;
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "DERECHA" -> PerfilJugador.PiernaHabil.DERECHA;
            case "IZQUIERDA" -> PerfilJugador.PiernaHabil.IZQUIERDA;
            case "AMBIDIESTRO", "AMBIDIESTRA" -> PerfilJugador.PiernaHabil.AMBIDIESTRO;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La pierna hábil seleccionada no es válida.");
        };
    }

    private static String normalizarCategoria(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.contains("PRIMERA")) return "PRIMERA";
        if (normalized.contains("SEGUNDA")) return "SEGUNDA";
        if (normalized.contains("TERCERA")) return "TERCERA";
        if (normalized.contains("ASPIRANTE")) return "ASPIRANTE";
        if (normalized.contains("AMATEUR")) return "AMATEUR";
        return normalized;
    }

    @Transactional(noRollbackFor = {BadCredentialsException.class, ResponseStatusException.class})
    public AuthDtos.AuthData login(AuthDtos.LoginRequest request) {
        if (request == null || blank(request.email()) || blank(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        }
        Usuario usuario = usuarioRepository.findByEmailForLogin(request.email().trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos."));
        LocalDateTime now = LocalDateTime.now();
        if (usuario.getLoginLockedUntil() != null && usuario.getLoginLockedUntil().isAfter(now)) {
            long remainingSeconds = Math.max(1, java.time.Duration.between(now, usuario.getLoginLockedUntil()).toSeconds());
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Cuenta bloqueada temporalmente. Intenta de nuevo en " + remainingSeconds + " segundos.");
        }
        if (usuario.getLoginLockedUntil() != null) {
            usuario.setLoginLockedUntil(null);
            usuario.setFailedLoginAttempts(0);
        }
        if (usuario.getEstado() != Usuario.EstadoUsuario.ACTIVO) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        }
        if (!Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Confirma primero el correo con el código enviado al registrarte.");
        }
        if (!passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            int attempts = (usuario.getFailedLoginAttempts() == null ? 0 : usuario.getFailedLoginAttempts()) + 1;
            if (attempts >= 3) {
                usuario.setFailedLoginAttempts(attempts);
                usuario.setLoginLockedUntil(now.plusSeconds(30));
                usuarioRepository.save(usuario);
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Contraseña incorrecta tres veces. La cuenta queda bloqueada por 30 segundos.");
            }
            usuario.setFailedLoginAttempts(attempts);
            usuarioRepository.save(usuario);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Contraseña incorrecta. Intento " + attempts + " de 3.");
        }
        usuario.setFailedLoginAttempts(0);
        usuario.setLoginLockedUntil(null);
        usuarioRepository.save(usuario);
        return emitirSesion(usuario);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthDtos.AuthData verificarCorreo(AuthDtos.VerifyCodeRequest request) {
        if (request == null || blank(request.email()) || blank(request.code())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Correo y código son obligatorios.");
        }
        Usuario usuario = usuarioRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("El código no es válido o venció."));
        VerificacionUsuario.Proposito proposito = Boolean.TRUE.equals(usuario.getEmailVerificado())
                ? VerificacionUsuario.Proposito.INICIO_SESION : VerificacionUsuario.Proposito.REGISTRO;
        VerificacionUsuario verificacion = verificacionRepository
                .findFirstByUsuario_IdUsuarioAndPropositoAndUsadoEnIsNullOrderByFechaCreacionDesc(
                        usuario.getIdUsuario(), proposito)
                .orElseThrow(() -> new BadCredentialsException("El código no es válido o venció."));
        if (verificacion.getFechaExpiracion().isBefore(LocalDateTime.now()) || verificacion.getIntentos() >= 5) {
            throw new BadCredentialsException("El código no es válido o venció.");
        }
        verificacion.setIntentos(verificacion.getIntentos() + 1);
        if (!MessageDigest.isEqual(verificacion.getCodigoHash().getBytes(StandardCharsets.US_ASCII),
                hash(request.code().trim()).getBytes(StandardCharsets.US_ASCII))) {
            verificacionRepository.save(verificacion);
            throw new BadCredentialsException("El código no es válido o venció.");
        }
        verificacion.setUsadoEn(LocalDateTime.now());
        verificacionRepository.save(verificacion);
        if (proposito == VerificacionUsuario.Proposito.REGISTRO) {
            usuario.setEmailVerificado(true);
            usuarioRepository.save(usuario);
        }
        return emitirSesion(usuario);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthDtos.AuthData renovar(String refreshToken) {
        if (blank(refreshToken)) throw new BadCredentialsException("La sesión venció. Inicia sesión nuevamente.");
        SesionUsuario anterior = sesionRepository.findByRefreshTokenHash(hash(refreshToken))
                .orElseThrow(() -> new BadCredentialsException("La sesión venció. Inicia sesión nuevamente."));
        if (anterior.getRevocadoEn() != null) {
            List<SesionUsuario> activas = sesionRepository
                    .findByUsuario_IdUsuarioAndRevocadoEnIsNull(anterior.getUsuario().getIdUsuario());
            activas.forEach(sesion -> sesion.setRevocadoEn(LocalDateTime.now()));
            sesionRepository.saveAll(activas);
            throw new BadCredentialsException("Se detectó la reutilización de una sesión anterior. Inicia sesión nuevamente.");
        }
        if (anterior.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("La sesión venció. Inicia sesión nuevamente.");
        }
        anterior.setRevocadoEn(LocalDateTime.now());
        sesionRepository.save(anterior);
        return emitirSesion(anterior.getUsuario());
    }

    @Transactional
    public void cerrarSesion(Long idUsuario, String refreshToken) {
        if (blank(refreshToken)) return;
        sesionRepository.findByRefreshTokenHash(hash(refreshToken)).ifPresent(sesion -> {
            if (sesion.getUsuario().getIdUsuario().equals(idUsuario) && sesion.getRevocadoEn() == null) {
                sesion.setRevocadoEn(LocalDateTime.now());
                sesionRepository.save(sesion);
            }
        });
    }

    @Transactional
    public AuthDtos.UserData updateCurrentUser(Long id, AuthDtos.UpdateProfileRequest request) {
        if (request == null || (blank(request.nombre()) && request.telefono() == null
                && blank(request.posicionPrincipal()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa algún dato para actualizar.");
        }
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (!blank(request.nombre())) {
            String[] partes = request.nombre().trim().split("\\s+", 2);
            usuario.setNombres(partes[0]);
            usuario.setApellidos(partes.length == 1 ? "Por completar" : partes[1]);
        }
        if (request.telefono() != null) {
            String telefono = request.telefono().trim();
            usuario.setTelefono(telefono.isEmpty() ? null : telefono);
        }
        if (!blank(request.posicionPrincipal())) {
            PerfilJugador perfil = perfilJugadorRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Este perfil no tiene ficha de jugador."));
            perfil.setPosicionPrincipal(parsePosicion(request.posicionPrincipal()));
            perfilJugadorRepository.save(perfil);
        }
        return datosUsuario(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserData currentUser(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        return datosUsuario(usuario);
    }

    @Transactional
    public void solicitarRecuperacion(AuthDtos.ForgotPasswordRequest request) {
        if (request == null || blank(request.email())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa el correo asociado a tu cuenta.");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        usuarioRepository.findByEmail(email)
                .filter(usuario -> usuario.getEstado() == Usuario.EstadoUsuario.ACTIVO)
                .ifPresent(usuario -> enviarCodigo(usuario, VerificacionUsuario.Proposito.RECUPERACION));
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthDtos.RecoveryToken verificarCodigoRecuperacion(AuthDtos.RecoveryCodeRequest request) {
        if (request == null || blank(request.email()) || blank(request.code())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa el correo y el código de 6 dígitos.");
        }
        Usuario usuario = usuarioRepository.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BadCredentialsException("El código no es válido o venció."));
        VerificacionUsuario verificacion = verificacionRepository
                .findFirstByUsuario_IdUsuarioAndPropositoAndUsadoEnIsNullOrderByFechaCreacionDesc(
                        usuario.getIdUsuario(), VerificacionUsuario.Proposito.RECUPERACION)
                .orElseThrow(() -> new BadCredentialsException("El código no es válido o venció."));
        if (verificacion.getFechaExpiracion().isBefore(LocalDateTime.now()) || verificacion.getIntentos() >= 5) {
            throw new BadCredentialsException("El código no es válido o venció.");
        }
        verificacion.setIntentos(verificacion.getIntentos() + 1);
        if (!MessageDigest.isEqual(verificacion.getCodigoHash().getBytes(StandardCharsets.US_ASCII),
                hash(request.code().trim()).getBytes(StandardCharsets.US_ASCII))) {
            verificacionRepository.save(verificacion);
            throw new BadCredentialsException("El código no es válido o venció.");
        }
        verificacion.setUsadoEn(LocalDateTime.now());
        verificacionRepository.save(verificacion);
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String resetToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        usuario.setTokenRecuperacion(hash(resetToken));
        usuario.setExpiracionToken(LocalDateTime.now().plusMinutes(10));
        // El código de recuperación demuestra que la persona controla el correo de la cuenta.
        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);
        return new AuthDtos.RecoveryToken(resetToken);
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public void restablecerPassword(AuthDtos.ResetPasswordRequest request) {
        if (request == null || blank(request.resetToken()) || blank(request.password())
                || !request.password().equals(request.passwordConfirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa la nueva contraseña y su confirmación.");
        }
        if (request.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 8 caracteres.");
        }
        Usuario usuario = usuarioRepository.findByTokenRecuperacion(hash(request.resetToken().trim()))
                .orElseThrow(() -> new BadCredentialsException("La verificación venció. Solicita un código nuevo."));
        if (usuario.getExpiracionToken() == null || usuario.getExpiracionToken().isBefore(LocalDateTime.now())) {
            usuario.setTokenRecuperacion(null);
            usuario.setExpiracionToken(null);
            usuarioRepository.save(usuario);
            throw new BadCredentialsException("La verificación venció. Solicita un código nuevo.");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setFailedLoginAttempts(0);
        usuario.setLoginLockedUntil(null);
        usuario.setTokenRecuperacion(null);
        usuario.setExpiracionToken(null);
        usuarioRepository.save(usuario);
        sesionRepository.findByUsuario_IdUsuarioAndRevocadoEnIsNull(usuario.getIdUsuario()).forEach(sesion -> {
            sesion.setRevocadoEn(LocalDateTime.now());
            sesionRepository.save(sesion);
        });
    }

    private void enviarCodigo(Usuario usuario, VerificacionUsuario.Proposito proposito) {
        if (smtpHost.isBlank() || mailSenderProvider.getIfAvailable() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El envío de correo no está configurado; la autenticación está temporalmente deshabilitada.");
        }
        verificacionRepository.findFirstByUsuario_IdUsuarioAndPropositoAndUsadoEnIsNullOrderByFechaCreacionDesc(
                usuario.getIdUsuario(), proposito).ifPresent(anterior -> {
            if (anterior.getFechaCreacion().isAfter(LocalDateTime.now().minusSeconds(60))) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Espera un minuto antes de solicitar otro código.");
            }
            anterior.setUsadoEn(LocalDateTime.now());
            verificacionRepository.save(anterior);
        });
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        LocalDateTime now = LocalDateTime.now();
        VerificacionUsuario verificacion = VerificacionUsuario.builder().usuario(usuario).proposito(proposito)
                .codigoHash(hash(code)).fechaCreacion(now).fechaExpiracion(now.plusMinutes(codeMinutes))
                .intentos(0).build();
        verificacionRepository.save(verificacion);
        try {
            JavaMailSender mailSender = mailSenderProvider.getObject();
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper message = new MimeMessageHelper(
                    mimeMessage, true, StandardCharsets.UTF_8.name());
            String nombre = (usuario.getNombres() + " " + usuario.getApellidos()).trim();
            String saludo = HtmlUtils.htmlEscape(nombre.isBlank() ? "futbolista" : nombre);
            String motivo = switch (proposito) {
                case REGISTRO -> "Solicitaste crear una cuenta en RetoFut. Para confirmar tu correo y activar tu cuenta, ingresa este código en la aplicación:";
                case INICIO_SESION -> "Solicitaste verificar tu identidad para iniciar sesión en RetoFut. Ingresa este código en la aplicación:";
                case RECUPERACION -> "Solicitaste restablecer la contraseña de tu cuenta de RetoFut. Ingresa este código en la aplicación para crear una contraseña nueva:";
            };
            String plainText = "Hola " + nombre + ",\n\n" + motivo + "\n\n"
                    + "Código: " + code + "\nVence en " + codeMinutes + " minutos.\n\n"
                    + "Si no hiciste esta solicitud, puedes ignorar este correo.";
            String titulo = proposito == VerificacionUsuario.Proposito.RECUPERACION
                    ? "Recupera tu cuenta" : "Verifica tu correo";
            String html = """
                    <!doctype html>
                    <html lang="es">
                    <head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0"></head>
                    <body style="margin:0;padding:0;background:#f1f5f2;font-family:Arial,Helvetica,sans-serif;color:#173b2b;">
                      <div style="display:none;max-height:0;overflow:hidden;opacity:0;">Tu código RetoFut vence en %d minutos.</div>
                      <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f1f5f2;padding:28px 12px;">
                        <tr><td align="center">
                          <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:560px;background:#ffffff;border-radius:20px;overflow:hidden;box-shadow:0 8px 28px rgba(15,60,37,.10);">
                            <tr><td style="background:#103f29;padding:28px 30px;text-align:center;">
                              <div style="display:inline-block;border:1px solid rgba(150,240,51,.45);border-radius:14px;padding:9px 16px;color:#9af044;font-size:13px;font-weight:700;letter-spacing:2px;">⚽ RETOFUT</div>
                              <div style="margin-top:14px;color:#ffffff;font-size:13px;letter-spacing:1px;">FÚTBOL · COMUNIDAD · JUEGO</div>
                            </td></tr>
                            <tr><td style="padding:32px 30px 12px;">
                              <p style="margin:0 0 10px;font-size:16px;color:#173b2b;">¡Hola %s!</p>
                              <h1 style="margin:0 0 16px;font-size:25px;line-height:1.25;color:#103f29;">%s</h1>
                              <p style="margin:0;font-size:15px;line-height:1.65;color:#53665c;">%s</p>
                            </td></tr>
                            <tr><td align="center" style="padding:22px 24px 18px;">
                              <div style="display:inline-block;min-width:230px;padding:18px 24px;background:#f2fae9;border:1px solid #d6f2b7;border-radius:16px;">
                                <div style="margin-bottom:8px;color:#547446;font-size:11px;font-weight:700;letter-spacing:2px;">TU CÓDIGO DE SEGURIDAD</div>
                                <div style="font-size:38px;line-height:1.2;font-weight:800;letter-spacing:10px;color:#103f29;">%s</div>
                              </div>
                            </td></tr>
                            <tr><td style="padding:0 30px 28px;">
                              <p style="margin:0 0 12px;text-align:center;font-size:13px;line-height:1.6;color:#66756d;">El código vence en <strong style="color:#173b2b;">%d minutos</strong>. Por seguridad, no lo compartas con nadie.</p>
                              <div style="height:1px;background:#e7eee9;margin:20px 0;"></div>
                              <p style="margin:0;text-align:center;font-size:12px;line-height:1.6;color:#87938c;">Si no solicitaste esta verificación, ignora este mensaje. No se realizará ningún cambio en tu cuenta.</p>
                            </td></tr>
                            <tr><td style="background:#f8faf8;padding:18px 24px;text-align:center;color:#87938c;font-size:11px;">© RetoFut · Hecho para la comunidad futbolera</td></tr>
                          </table>
                        </td></tr>
                      </table>
                    </body>
                    </html>
                    """.formatted(codeMinutes, saludo, HtmlUtils.htmlEscape(titulo),
                    HtmlUtils.htmlEscape(motivo), code, codeMinutes);

            message.setFrom(from);
            message.setTo(usuario.getEmail());
            message.setSubject(proposito == VerificacionUsuario.Proposito.RECUPERACION
                    ? "RetoFut | código para recuperar tu contraseña"
                    : "RetoFut | verifica tu correo");
            message.setText(plainText, html);
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el código de verificación. Inténtalo nuevamente.", e);
        }
    }

    private AuthDtos.AuthData emitirSesion(Usuario usuario) {
        if (usuario.getEstado() != Usuario.EstadoUsuario.ACTIVO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta no está activa.");
        }
        List<String> roles = usuarioRolRepository.findByUsuario_IdUsuario(usuario.getIdUsuario()).stream()
                .map(relacion -> relacion.getRol().getNombre()).distinct().sorted().toList();
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(usuario.getIdUsuario().toString())
                .issuedAt(now).expiresAt(now.plus(tokenMinutes, ChronoUnit.MINUTES)).claim("roles", roles).build();
        String access = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        LocalDateTime created = LocalDateTime.now();
        sesionRepository.save(SesionUsuario.builder().usuario(usuario).refreshTokenHash(hash(refresh))
                .fechaCreacion(created).fechaExpiracion(created.plusDays(refreshDays)).build());
        return new AuthDtos.AuthData(access, "Bearer", tokenMinutes * 60, refresh,
                refreshDays * 24 * 60 * 60, datosUsuario(usuario));
    }

    private AuthDtos.UserData datosUsuario(Usuario usuario) {
        List<String> roles = usuarioRolRepository.findByUsuario_IdUsuario(usuario.getIdUsuario()).stream()
                .map(relacion -> relacion.getRol().getNombre()).distinct().sorted().toList();
        return new AuthDtos.UserData(usuario.getIdUsuario(), usuario.getNombres() + " " + usuario.getApellidos(),
                usuario.getEmail(), usuario.getTelefono(), usuario.getFotoPerfil(),
                roles.stream().findFirst().orElse("JUGADOR_LIBRE"), roles);
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo procesar el token de autenticación.", exception);
        }
    }
}
