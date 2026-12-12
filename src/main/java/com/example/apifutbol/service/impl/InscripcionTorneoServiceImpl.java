package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.EquipoJugadorInvitadoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.MiembroEquipoRepository;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.service.InscripcionTorneoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

@Service
public class InscripcionTorneoServiceImpl implements InscripcionTorneoService {

    @Autowired
    private InscripcionTorneoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private TorneoRepository torneoRepository;

    @Autowired
    private MiembroEquipoRepository miembroRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Autowired
    private EquipoJugadorInvitadoRepository guestRepository;

    @Autowired
    private TournamentLifecycleService lifecycleService;

    @Transactional(readOnly = true)
    public java.util.List<InscripcionTorneo> findMineByTeamMembership(Long userId) {
        return repository.findAllForTeamMember(userId);
    }

    @Transactional
    public InscripcionTorneo requestEnrollment(Long captainId, Long tournamentId, Long teamId) {
        Torneo tournament = torneoRepository.findById(tournamentId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Torneo no encontrado."));
        var team = equipoRepository.findDetailedById(teamId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Equipo no encontrado."));
        if (team.getCapitan() == null || !captainId.equals(team.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el capitán puede inscribir a su equipo.");
        }
        if (tournament.getEstadoAprobacion() != Torneo.EstadoAprobacion.APROBADO) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Este torneo aún no fue aprobado por el dueño de la sede.");
        }
        if (tournament.getEstado() != Torneo.Estado.INSCRIPCIONES_ABIERTAS
                || tournament.getFechaLimiteInscripcion() == null
                || !tournament.getFechaLimiteInscripcion().isAfter(LocalDateTime.now(ZoneId.of("America/Lima")))) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Las inscripciones de este torneo ya cerraron.");
        }
        long activeRegistrations = repository.countByTorneo_IdTorneoAndEstadoInscripcionIn(tournamentId,
                java.util.List.of(InscripcionTorneo.EstadoInscripcion.SOLICITADA, InscripcionTorneo.EstadoInscripcion.APROBADA));
        if (activeRegistrations >= tournament.getMaxEquipos()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "El torneo ya alcanzó el máximo de equipos.");
        }

        long activePlayers = miembroRepository.findByEquipo_IdEquipo(teamId).stream()
                .filter(member -> member.getEstadoMembresia() == com.example.apifutbol.entity.MiembroEquipo.EstadoMembresia.ACTIVO)
                .count()
                + guestRepository.countByEquipo_IdEquipo(teamId);

        int maxPlayers = tournament.getParticipantesPorEquipo() != null ? tournament.getParticipantesPorEquipo() : 12;
        int minPlayers = tournament.getModalidad() != null && tournament.getModalidad().name().contains("11") ? 11 : 7;

        if (activePlayers < minPlayers) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "Tu equipo necesita al menos " + minPlayers + " jugadores (incluyendo invitados) para inscribirse. Actualmente tienes " + activePlayers + ".");
        }
        if (activePlayers > maxPlayers) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "El equipo supera el límite de " + maxPlayers + " jugadores permitido por el torneo.");
        }

        Optional<InscripcionTorneo> existingOpt =
                repository.findByTorneo_IdTorneoAndEquipo_IdEquipo(tournamentId, teamId);
        if (existingOpt.isPresent()) {
            InscripcionTorneo existing = existingOpt.get();
            if (existing.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.APROBADA
                    || existing.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.SOLICITADA) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "Este equipo ya tiene una solicitud en el torneo.");
            }
        }

        InscripcionTorneo registration = existingOpt
                .orElseGet(() -> InscripcionTorneo.builder().torneo(tournament).equipo(team).build());
        registration.setTorneo(tournament);
        registration.setEquipo(team);
        registration.setEstadoInscripcion(InscripcionTorneo.EstadoInscripcion.SOLICITADA);
        registration.setEstadoPago(InscripcionTorneo.EstadoPago.PENDIENTE);
        registration.setFechaInscripcion(LocalDateTime.now(ZoneId.of("America/Lima")));
        InscripcionTorneo saved = repository.save(registration);

        if (tournament.getLocal() != null && tournament.getLocal().getPropietario() != null) {
            notificacionRepository.save(Notificacion.builder()
                    .usuarioDestino(tournament.getLocal().getPropietario())
                    .titulo("Nueva solicitud para tu torneo")
                    .cuerpo(team.getNombre() + " solicita ingresar a " + tournament.getNombre() + ".")
                    .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                    .rutaNavegacion("torneos/" + tournamentId + "/inscripciones")
                    .leido(false)
                    .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                    .build());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public InscripcionTorneo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("InscripcionTorneo no encontrado."));
    }

    @Transactional
    @Override
    public InscripcionTorneo create(InscripcionTorneo obj) {
        if (obj.getTorneo() == null || obj.getTorneo().getIdTorneo() == null) {
            throw new IllegalArgumentException("Debe indicar torneo.");
        }
        obj.setTorneo(torneoRepository.findById(obj.getTorneo().getIdTorneo())
                .orElseThrow(() -> new IllegalArgumentException("No existe torneo con el ID indicado.")));
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));

        Torneo torneo = obj.getTorneo();
        if (torneo.getEstado() != Torneo.Estado.INSCRIPCIONES_ABIERTAS
                || torneo.getFechaLimiteInscripcion() == null
                || !torneo.getFechaLimiteInscripcion().isAfter(LocalDateTime.now(ZoneId.of("America/Lima")))) {
            throw new IllegalStateException("Las inscripciones de este torneo ya cerraron.");
        }
        if (repository.countByTorneo_IdTorneo(torneo.getIdTorneo()) >= torneo.getMaxEquipos()) {
            throw new IllegalStateException("El torneo ya alcanzó el máximo de equipos.");
        }
        long players = miembroRepository.countByEquipo_IdEquipo(obj.getEquipo().getIdEquipo())
                + guestRepository.countByEquipo_IdEquipo(obj.getEquipo().getIdEquipo());
        if (players > torneo.getParticipantesPorEquipo()) {
            throw new IllegalStateException("El equipo supera el límite de participantes permitido.");
        }
        obj.setIdInscripcion(null);
        obj.setFechaInscripcion(LocalDateTime.now(ZoneId.of("America/Lima")));
        InscripcionTorneo saved = repository.save(obj);
        notificacionRepository.save(Notificacion.builder()
                .usuarioDestino(torneo.getLocal().getPropietario())
                .titulo("Nueva solicitud para tu torneo")
                .cuerpo(obj.getEquipo().getNombre() + " quiere inscribirse en " + torneo.getNombre() + ". Revisa la solicitud y acepta o rechaza al equipo.")
                .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                .rutaNavegacion("torneos/" + torneo.getIdTorneo() + "/inscripciones")
                .leido(false)
                .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                .build());
        return saved;
    }

    @Transactional
    @Override
    public InscripcionTorneo update(Long id, InscripcionTorneo obj) {
        InscripcionTorneo existente = this.findById(id);
        if (obj.getTorneo() == null || obj.getTorneo().getIdTorneo() == null) {
            throw new IllegalArgumentException("Debe indicar torneo.");
        }
        obj.setTorneo(torneoRepository.findById(obj.getTorneo().getIdTorneo())
                .orElseThrow(() -> new IllegalArgumentException("No existe torneo con el ID indicado.")));
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));

        existente.setTorneo(obj.getTorneo());
        existente.setEquipo(obj.getEquipo());
        existente.setGrupo(obj.getGrupo());
        existente.setEstadoPago(obj.getEstadoPago());
        existente.setEstadoInscripcion(obj.getEstadoInscripcion());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        InscripcionTorneo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional
    public InscripcionTorneo decidirInscripcion(Long id, Long propietarioId, String decision) {
        InscripcionTorneo inscripcion = this.findById(id);
        Torneo torneo = inscripcion.getTorneo();
        if (torneo.getLocal() == null || torneo.getLocal().getPropietario() == null
                || !propietarioId.equals(torneo.getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el dueño de la sede puede decidir esta inscripción.");
        }
        String normalized = decision == null ? "" : decision.trim().toUpperCase();
        if (normalized.equals("ACEPTAR") || normalized.equals("APROBADA")) {
            inscripcion.setEstadoInscripcion(InscripcionTorneo.EstadoInscripcion.APROBADA);
        } else if (normalized.equals("RECHAZAR") || normalized.equals("DESCALIFICADO")) {
            inscripcion.setEstadoInscripcion(InscripcionTorneo.EstadoInscripcion.DESCALIFICADO);
        } else {
            throw new IllegalArgumentException("La decisión debe ser ACEPTAR o RECHAZAR.");
        }
        InscripcionTorneo saved = repository.save(inscripcion);
        notificacionRepository.save(Notificacion.builder()
                .usuarioDestino(inscripcion.getEquipo().getCapitan())
                .titulo("Respuesta a tu solicitud de torneo")
                .cuerpo("Tu equipo " + inscripcion.getEquipo().getNombre() + " fue "
                        + (inscripcion.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.APROBADA ? "aceptado" : "rechazado")
                        + " en " + torneo.getNombre() + ".")
                .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                .rutaNavegacion("torneos/" + torneo.getIdTorneo())
                .leido(false)
                .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                .build());
        if (inscripcion.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.APROBADA) {
            long approvedCount = repository.countByTorneo_IdTorneoAndEstadoInscripcionIn(
                    torneo.getIdTorneo(),
                    java.util.List.of(InscripcionTorneo.EstadoInscripcion.APROBADA));
            if (approvedCount >= torneo.getMaxEquipos()
                    && torneo.getEstado() == Torneo.Estado.INSCRIPCIONES_ABIERTAS) {
                torneo.setEstado(Torneo.Estado.INSCRIPCIONES_CERRADAS);
                torneoRepository.save(torneo);
                lifecycleService.reservarCanchaSiCorresponde(torneo);
            }
        }
        return saved;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> listarPorTorneo(Long idTorneo, Pageable pageable) {
        return repository.findByTorneo_IdTorneo(idTorneo, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> listarPorEquipo(Long idEquipo, Pageable pageable) {
        return repository.findByEquipo_IdEquipo(idEquipo, pageable);
    }
}
