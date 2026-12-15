package com.example.apifutbol.service;

import com.example.apifutbol.entity.*;
import com.example.apifutbol.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class PartidoChallengeService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final PartidoRepository matches;
    private final EquipoRepository teams;
    private final UsuarioRepository users;
    private final MiembroEquipoRepository memberships;
    private final SolicitudRetoPartidoRepository challenges;
    private final NotificacionRepository notifications;

    public record ChallengeRequest(Long idEquipo) {}
    public record JoinPrivateRequest(String codigoAcceso, Long idEquipo) {}
    public record OrganizerTeamRequest(Long idEquipo) {}
    public record ChallengeDecision(String decision) {}
    public record ChallengeDto(Long idSolicitudReto, Long idPartido, Long idEquipo, String nombreEquipo,
                               String nombreSolicitante, String estado, LocalDateTime fechaSolicitud) {
        public static ChallengeDto from(SolicitudRetoPartido challenge) {
            var team = challenge.getEquipoRetador();
            var captain = challenge.getCapitanSolicitante();
            return new ChallengeDto(challenge.getIdSolicitudReto(), challenge.getPartido().getIdPartido(),
                    team.getIdEquipo(), team.getNombre(),
                    (captain.getNombres() + " " + captain.getApellidos()).trim(), challenge.getEstado().name(),
                    challenge.getFechaSolicitud());
        }
    }

    public PartidoChallengeService(PartidoRepository matches, EquipoRepository teams, UsuarioRepository users,
                                   MiembroEquipoRepository memberships, SolicitudRetoPartidoRepository challenges,
                                   NotificacionRepository notifications) {
        this.matches = matches; this.teams = teams; this.users = users;
        this.memberships = memberships;
        this.challenges = challenges; this.notifications = notifications;
    }

    /** Une a un equipo invitado a un partido PRIVADO usando el código PIN de 6 dígitos (solo si la sede ya aprobó la reserva). */
    @Transactional
    public Partido joinPrivateByCode(Long captainId, JoinPrivateRequest request) {
        if (request == null || request.codigoAcceso() == null || !request.codigoAcceso().trim().matches("\\d{6}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un código privado válido de 6 dígitos.");
        }
        if (request.idEquipo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el equipo que capitaneas para unirte.");
        }
        Partido match = matches.findFirstByCodigoAcceso(request.codigoAcceso().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe ningún partido privado con ese código."));
        if (match.getTipoAcceso() != Partido.TipoAcceso.PRIVADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese partido no es privado.");
        }
        if (match.getEstadoPartido() == Partido.EstadoPartido.PENDIENTE_APROBACION
                || match.getReserva() == null
                || match.getReserva().getEstadoReserva() != ReservaCancha.EstadoReserva.CONFIRMADA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La sede todavía no confirma la reserva de este partido privado.");
        }
        if (match.getEstadoPartido() != Partido.EstadoPartido.BUSCANDO_RIVAL || match.getEquipoVisitante() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este partido privado ya tiene rival confirmado.");
        }

        Equipo team = teams.findDetailedById(request.idEquipo()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos tu equipo."));
        if (team.getCapitan() == null || !captainId.equals(team.getCapitan().getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el capitán del equipo puede aceptar un partido privado.");
        }

        ensureOrganizerTeam(match);
        if (match.getEquipoLocal() != null && match.getEquipoLocal().getIdEquipo().equals(team.getIdEquipo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese equipo ya organiza este partido.");
        }
        String format = match.getFormato() == null ? "" : match.getFormato().replaceAll("\\D", "");
        String teamFormat = team.getFormatoPreferido() == null ? "" : team.getFormatoPreferido().replaceAll("\\D", "");
        if (!teamFormat.isBlank() && !format.isBlank() && !teamFormat.equals(format)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La modalidad de tu equipo no coincide con la del partido.");
        }

        match.setEquipoVisitante(team);
        match.setEstadoPartido(Partido.EstadoPartido.PROGRAMADO);
        match.setMensajeEstado("Match privado confirmado con " + team.getNombre() + ".");
        Partido saved = matches.save(match);

        notify(match.getCreador(), "¡Match privado confirmado!",
                team.getNombre() + " ingresó tu código privado y confirmó el partido.",
                "match_detail/" + saved.getIdPartido());
        return saved;
    }

    @Transactional
    public Partido assignOrganizerTeam(Long userId, Long matchId, OrganizerTeamRequest request) {
        Partido match = matches.findById(matchId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        if (match.getCreador() == null || !userId.equals(match.getCreador().getIdUsuario()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo quien creó el partido puede elegir el equipo organizador.");
        if (request == null || request.idEquipo() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el equipo que organizó el partido.");
        if (match.getEquipoLocal() != null && !request.idEquipo().equals(match.getEquipoLocal().getIdEquipo()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este partido ya tiene otro equipo organizador.");
        Equipo team = teams.findDetailedById(request.idEquipo()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos ese equipo."));
        if (team.getCapitan() == null || !userId.equals(team.getCapitan().getIdUsuario()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes asociar un equipo que capitaneas.");
        if (match.getEstadoPartido() != Partido.EstadoPartido.PENDIENTE_APROBACION
                && match.getEstadoPartido() != Partido.EstadoPartido.BUSCANDO_RIVAL)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El partido ya no permite cambiar el equipo organizador.");
        match.setEquipoLocal(team);
        return matches.save(match);
    }

    @Transactional
    public SolicitudRetoPartido request(Long captainId, Long matchId, ChallengeRequest request) {
        Partido match = matches.findById(matchId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        if (match.getTipoAcceso() != Partido.TipoAcceso.PUBLICO)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este partido es privado. Solo puedes unirte con el código PIN.");
        if (request == null || request.idEquipo() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el equipo que lanzará el reto.");
        Equipo team = teams.findDetailedById(request.idEquipo()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos ese equipo."));
        boolean isCaptain = team.getCapitan() != null && captainId.equals(team.getCapitan().getIdUsuario());
        if (!isCaptain)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el capitán del equipo puede enviar este reto.");

        SolicitudRetoPartido challenge = challenges.findByPartido_IdPartidoAndEquipoRetador_IdEquipo(matchId, team.getIdEquipo())
                .orElse(null);
        if (challenge != null && challenge.getEstado() == SolicitudRetoPartido.Estado.PENDIENTE) return challenge;
        if (challenge != null && challenge.getEstado() == SolicitudRetoPartido.Estado.ACEPTADO
                && match.getEquipoVisitante() != null
                && match.getEquipoVisitante().getIdEquipo().equals(team.getIdEquipo())) return challenge;

        ensureOrganizerTeam(match);
        if (match.getEquipoLocal() != null && match.getEquipoLocal().getIdEquipo().equals(team.getIdEquipo()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese equipo ya organiza este partido.");
        String format = match.getFormato() == null ? "" : match.getFormato().replaceAll("\\D", "");
        String teamFormat = team.getFormatoPreferido() == null ? "" : team.getFormatoPreferido().replaceAll("\\D", "");
        if (!teamFormat.isBlank() && !format.isBlank() && !teamFormat.equals(format))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La modalidad del equipo no coincide con el partido.");
        validateChallengeable(match);
        Usuario captain = users.findById(captainId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida."));
        if (challenge != null && challenge.getEstado() == SolicitudRetoPartido.Estado.ACEPTADO)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese equipo ya fue aceptado para el partido.");
        if (challenge == null) challenge = new SolicitudRetoPartido();
        challenge.setPartido(match);
        challenge.setEquipoRetador(team);
        challenge.setCapitanSolicitante(captain);
        challenge.setEstado(SolicitudRetoPartido.Estado.PENDIENTE);
        challenge.setFechaSolicitud(LocalDateTime.now(LIMA));
        challenge.setFechaDecision(null);
        challenge = challenges.save(challenge);
        notify(match.getCreador(), "Nuevo reto para tu partido", team.getNombre() + " quiere jugar contra tu equipo.",
                "match_detail/" + matchId);
        return challenge;
    }

    @Transactional(readOnly = true)
    public List<ChallengeDto> pendingForOwner(Long userId, Long matchId) {
        Partido match = matches.findById(matchId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        requireOwner(match, userId);
        return challenges.findByPartido_IdPartidoAndEstadoOrderByFechaSolicitudAsc(matchId,
                SolicitudRetoPartido.Estado.PENDIENTE).stream().map(ChallengeDto::from).toList();
    }

    @Transactional
    public SolicitudRetoPartido decide(Long userId, Long matchId, Long challengeId, ChallengeDecision decision) {
        Partido match = matches.findById(matchId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        requireOwner(match, userId);
        if (match.getEstadoPartido() != Partido.EstadoPartido.BUSCANDO_RIVAL)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este partido ya no está buscando rival.");
        if (decision == null || decision.decision() == null
                || !(decision.decision().equalsIgnoreCase("ACEPTAR") || decision.decision().equalsIgnoreCase("RECHAZAR")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige aceptar o rechazar.");
        SolicitudRetoPartido challenge = challenges.findByIdSolicitudRetoAndPartido_IdPartido(challengeId, matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud de reto no encontrada."));
        if (challenge.getEstado() != SolicitudRetoPartido.Estado.PENDIENTE)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta solicitud ya fue respondida.");
        boolean accept = decision.decision().equalsIgnoreCase("ACEPTAR");
        challenge.setEstado(accept ? SolicitudRetoPartido.Estado.ACEPTADO : SolicitudRetoPartido.Estado.RECHAZADO);
        challenge.setFechaDecision(LocalDateTime.now(LIMA));
        if (accept) {
            ensureOrganizerTeam(match);
            match.setEquipoVisitante(challenge.getEquipoRetador());
            match.setEstadoPartido(Partido.EstadoPartido.PROGRAMADO);
            match.setMensajeEstado("Reto aceptado. " + challenge.getEquipoRetador().getNombre() + " será el equipo rival.");
            for (SolicitudRetoPartido pending : challenges.findByPartido_IdPartidoAndEstadoOrderByFechaSolicitudAsc(
                    matchId, SolicitudRetoPartido.Estado.PENDIENTE)) {
                if (!pending.getIdSolicitudReto().equals(challengeId)) {
                    pending.setEstado(SolicitudRetoPartido.Estado.RECHAZADO);
                    pending.setFechaDecision(LocalDateTime.now(LIMA));
                    notify(pending.getCapitanSolicitante(), "El partido ya tiene rival", "El organizador aceptó otro equipo para este partido.", "match_detail/" + matchId);
                }
            }
            notify(challenge.getCapitanSolicitante(), "Reto aceptado", "Tu equipo fue aceptado para jugar contra "
                    + (match.getEquipoLocal() == null ? "el organizador" : match.getEquipoLocal().getNombre()) + ".", "match_detail/" + matchId);
        } else {
            notify(challenge.getCapitanSolicitante(), "Reto rechazado", "El organizador rechazó la solicitud de "
                    + challenge.getEquipoRetador().getNombre() + ".", "match_detail/" + matchId);
        }
        challenges.save(challenge);
        matches.save(match);
        return challenge;
    }

    private void validateChallengeable(Partido match) {
        if (match.getTipoAcceso() != Partido.TipoAcceso.PUBLICO)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este partido es privado.");
        boolean openState = match.getEstadoPartido() == Partido.EstadoPartido.BUSCANDO_RIVAL
                || match.getEstadoPartido() == Partido.EstadoPartido.PROGRAMADO;
        if (!openState || match.getEquipoVisitante() != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El partido ya no acepta retos.");
        if (match.getReserva() == null || match.getReserva().getEstadoReserva() != ReservaCancha.EstadoReserva.CONFIRMADA)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cancha todavía no confirmó el partido.");
    }

    private void ensureOrganizerTeam(Partido match) {
        if (match.getEquipoLocal() != null) return;
        Long creatorId = match.getCreador() == null ? null : match.getCreador().getIdUsuario();
        List<Equipo> ownedTeams = creatorId == null ? List.of() : teams.findByCapitan_IdUsuario(creatorId);
        if (ownedTeams.size() == 1) {
            match.setEquipoLocal(ownedTeams.get(0));
            matches.save(match);
            return;
        }
        String reason = ownedTeams.isEmpty()
                ? "El organizador debe asociar un equipo a este partido antes de confirmar el rival."
                : "El organizador tiene varios equipos; debe elegir cuál representa este partido primero.";
        throw new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    private void requireOwner(Partido match, Long userId) {
        boolean creator = match.getCreador() != null && userId.equals(match.getCreador().getIdUsuario());
        boolean captain = match.getEquipoLocal() != null && match.getEquipoLocal().getCapitan() != null
                && userId.equals(match.getEquipoLocal().getCapitan().getIdUsuario());
        if (!creator && !captain) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el organizador puede responder los retos.");
    }

    private void notify(Usuario user, String title, String body, String route) {
        if (user != null) notifications.save(Notificacion.builder().usuarioDestino(user).titulo(title).cuerpo(body)
                .tipoNotificacion(Notificacion.TipoNotificacion.RETO_RECIBIDO).rutaNavegacion(route).build());
    }
}
