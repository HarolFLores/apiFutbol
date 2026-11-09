package com.example.apifutbol.auth;

import com.example.apifutbol.entity.*;
import com.example.apifutbol.repository.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
                       @Value("${spring.mail.host:}") String smtpHost) {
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
    }

    @Transactional
    public AuthDtos.PendingVerification register(AuthDtos.RegisterRequest request) {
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
        guardarFichaSeleccionada(roleName, request, usuario);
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

    private void guardarFichaSeleccionada(String roleName, AuthDtos.RegisterRequest request, Usuario usuario) {
        switch (roleName) {
            case "JUGADOR_LIBRE" -> perfilJugadorRepository.save(PerfilJugador.builder()
                    .usuario(usuario)
                    .apodo(blank(request.apodo()) ? null : request.apodo().trim())
                    .posicionPrincipal(parsePosicion(request.posicionPrincipal()))
                    .piernaHabil(parsePierna(request.piernaHabil()))
                    .build());
            case "ADMIN_CANCHA" -> localDeportivoRepository.save(LocalDeportivo.builder()
                    .propietario(usuario)
                    .nombreComercial(request.nombreComercial().trim())
                    .ruc(request.ruc().trim())
                    .direccion(request.direccion().trim())
                    .telefonoContacto(usuario.getTelefono())
                    .estado(LocalDeportivo.Estado.ACTIVO)
                    .build());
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

    @Transactional
    public AuthDtos.PendingVerification login(AuthDtos.LoginRequest request) {
        if (request == null || blank(request.email()) || blank(request.password())) {
            throw new BadCredentialsException("Correo o contraseña incorrectos.");
        }
        Usuario usuario = usuarioRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Correo o contraseña incorrectos."));
        if (usuario.getEstado() != Usuario.EstadoUsuario.ACTIVO
                || !passwordEncoder.matches(request.password(), usuario.getPasswordHash())) {
            throw new BadCredentialsException("Correo o contraseña incorrectos.");
        }
        VerificacionUsuario.Proposito proposito = Boolean.TRUE.equals(usuario.getEmailVerificado())
                ? VerificacionUsuario.Proposito.INICIO_SESION : VerificacionUsuario.Proposito.REGISTRO;
        enviarCodigo(usuario, proposito);
        return new AuthDtos.PendingVerification(usuario.getEmail(), proposito.name());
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

    @Transactional(readOnly = true)
    public AuthDtos.UserData currentUser(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        return datosUsuario(usuario);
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
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(usuario.getEmail());
        message.setSubject("Código de verificación de ChocoFulbo");
        message.setText("Tu código de verificación es " + code + ". Vence en " + codeMinutes + " minutos.");
        mailSenderProvider.getObject().send(message);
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
