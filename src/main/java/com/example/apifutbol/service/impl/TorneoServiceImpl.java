package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.entity.Cancha;
import com.example.apifutbol.service.TorneoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class TorneoServiceImpl implements TorneoService {

    @Autowired
    private TorneoRepository repository;

    @Autowired
    private LocalDeportivoRepository localDeportivoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private InscripcionTorneoRepository inscripcionRepository;

    @Autowired private CanchaRepository canchaRepository;
    @Autowired private NotificacionRepository notificacionRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> findAll(Pageable pageable) {
        return repository.findByEstadoAprobacionAndEstadoNot(Torneo.EstadoAprobacion.APROBADO, Torneo.Estado.CANCELADO, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Torneo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Torneo no encontrado."));
    }

    @Transactional
    @Override
    public Torneo create(Torneo obj) {
        validateTournament(obj);
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        validateVenuePaymentMethods(obj);
        obj.setCanchas(resolveTournamentCourts(obj));
        if (obj.getCanchas().size() != 1) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Selecciona una sola cancha para el torneo.");
        }
        if (obj.getOrganizador() == null || obj.getOrganizador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar organizador.");
        }
        if (obj.getOrganizador() != null) {
            obj.setOrganizador(usuarioRepository.findById(obj.getOrganizador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe organizador con el ID indicado.")));
        }
        obj.setIdTorneo(null);
        if (obj.getRecompensas() != null) {
            obj.getRecompensas().forEach(recompensa -> recompensa.setTorneo(obj));
            obj.getRecompensas().stream().filter(r -> Boolean.TRUE.equals(r.getMontoAutomatico()))
                    .forEach(r -> r.setMonto(obj.getCostoInscripcion().multiply(java.math.BigDecimal.valueOf(obj.getMaxEquipos()))));
        }
        Torneo saved = repository.save(obj);
        if (saved.getEstadoAprobacion() == Torneo.EstadoAprobacion.PENDIENTE
                && saved.getLocal().getPropietario() != null) {
            notificacionRepository.save(Notificacion.builder()
                    .usuarioDestino(saved.getLocal().getPropietario())
                    .titulo("Solicitud para organizar un torneo")
                    .cuerpo(saved.getOrganizador().getNombres() + " " + saved.getOrganizador().getApellidos()
                            + " solicita usar " + saved.getLocal().getNombreComercial() + " para el torneo " + saved.getNombre() + ".")
                    .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                    .rutaNavegacion("court_tournaments").build());
        }
        return saved;
    }

    @Transactional
    @Override
    public Torneo update(Long id, Torneo obj) {
        Torneo existente = this.findById(id);
        validateTournament(obj);
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        if (obj.getOrganizador() == null || obj.getOrganizador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar organizador.");
        }
        if (obj.getOrganizador() != null) {
            obj.setOrganizador(usuarioRepository.findById(obj.getOrganizador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe organizador con el ID indicado.")));
        }
        existente.setLocal(obj.getLocal());
        existente.setOrganizador(obj.getOrganizador());
        existente.setNombre(obj.getNombre());
        existente.setDescripcion(obj.getDescripcion());
        existente.setModalidad(obj.getModalidad());
        existente.setFormato(obj.getFormato());
        existente.setMaxEquipos(obj.getMaxEquipos());
        existente.setMinEquipos(obj.getMinEquipos());
        existente.setParticipantesPorEquipo(obj.getParticipantesPorEquipo());
        existente.setCostoInscripcion(obj.getCostoInscripcion());
        existente.setMediosPagoInscripcion(obj.getMediosPagoInscripcion());
        existente.setPremioCampeon(obj.getPremioCampeon());
        existente.setFechaInicio(obj.getFechaInicio());
        existente.setFechaLimiteInscripcion(obj.getFechaLimiteInscripcion());
        existente.setFechaFin(obj.getFechaFin());
        existente.setEstado(obj.getEstado());
        if (obj.getCanchas() != null && !obj.getCanchas().isEmpty()) {
            existente.setCanchas(resolveTournamentCourts(obj));
        }
        existente.getRecompensas().clear();
        if (obj.getRecompensas() != null) {
            obj.getRecompensas().forEach(recompensa -> {
                recompensa.setTorneo(existente);
                if (Boolean.TRUE.equals(recompensa.getMontoAutomatico())) {
                    recompensa.setMonto(obj.getCostoInscripcion().multiply(java.math.BigDecimal.valueOf(obj.getMaxEquipos())));
                }
                existente.getRecompensas().add(recompensa);
            });
        }
        return repository.save(existente);
    }

    @Transactional
    public Torneo updateOwned(Long actorId, Long id, Torneo obj, boolean fieldAdmin) {
        Torneo current = findById(id);
        if (current.getOrganizador() == null || !actorId.equals(current.getOrganizador().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el organizador puede editar este torneo.");
        }
        if (current.getEstado() == Torneo.Estado.CANCELADO || current.getEstado() == Torneo.Estado.FINALIZADO) {
            throw new IllegalStateException("No se puede editar un torneo cancelado o finalizado.");
        }
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null
                || !current.getLocal().getIdLocal().equals(obj.getLocal().getIdLocal())
                || obj.getOrganizador() == null || !actorId.equals(obj.getOrganizador().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes cambiar la sede ni el organizador del torneo.");
        }
        if (fieldAdmin && (current.getLocal().getPropietario() == null
                || !actorId.equals(current.getLocal().getPropietario().getIdUsuario()))) {
            throw new org.springframework.security.access.AccessDeniedException("Solo puedes editar torneos de tu sede.");
        }
        obj.setEstado(current.getEstado());
        long registered = inscripcionRepository.countByTorneo_IdTorneo(id);
        if (obj.getMaxEquipos() != null && obj.getMaxEquipos() < registered) {
            throw new IllegalArgumentException("El máximo no puede ser menor que los equipos ya inscritos.");
        }
        obj.setLocal(current.getLocal());
        obj.setOrganizador(current.getOrganizador());
        validateVenuePaymentMethods(obj);
        return update(id, obj);
    }

    private void validateVenuePaymentMethods(Torneo tournament) {
        String raw = tournament.getMediosPagoInscripcion();
        if (raw == null || raw.isBlank()) raw = "EFECTIVO";
        java.util.Set<String> methods = java.util.Arrays.stream(raw.split(","))
                .map(String::trim).map(String::toUpperCase).filter(value -> !value.isBlank())
                .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
        if (methods.isEmpty() || !java.util.Set.of("EFECTIVO", "YAPE", "PLIN").containsAll(methods)) {
            throw new IllegalArgumentException("Selecciona medios de pago válidos: efectivo, Yape o Plin.");
        }
        if (methods.contains("YAPE") && !Boolean.TRUE.equals(tournament.getLocal().getYapeActivo())) {
            throw new IllegalArgumentException("Yape no está habilitado en la sede elegida.");
        }
        if (methods.contains("PLIN") && !Boolean.TRUE.equals(tournament.getLocal().getPlinActivo())) {
            throw new IllegalArgumentException("Plin no está habilitado en la sede elegida.");
        }
        tournament.setMediosPagoInscripcion(String.join(",", methods));
    }

    private java.util.Set<Cancha> resolveTournamentCourts(Torneo request) {
        if (request.getCanchas() == null || request.getCanchas().isEmpty()) return new java.util.LinkedHashSet<>();
        Long venueId = request.getLocal() == null ? null : request.getLocal().getIdLocal();
        java.util.Set<Cancha> selected = new java.util.LinkedHashSet<>();
        for (Cancha requested : request.getCanchas()) {
            if (requested == null || requested.getIdCancha() == null) continue;
            Cancha court = canchaRepository.findById(requested.getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("Una de las canchas seleccionadas ya no existe."));
            if (venueId == null || court.getLocal() == null || !venueId.equals(court.getLocal().getIdLocal())) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST, "Las canchas deben pertenecer a la sede elegida.");
            }
            if (court.getEstado() != Cancha.Estado.DISPONIBLE) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT, "No puedes asignar una cancha en mantenimiento o inactiva.");
            }
            selected.add(court);
        }
        if (selected.isEmpty()) throw new IllegalArgumentException("Selecciona al menos una cancha para el torneo.");
        if (selected.size() > 1) throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Selecciona una sola cancha para el torneo.");
        return selected;
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Torneo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional
    public void cancelOwned(Long actorId, Long id, boolean fieldAdmin) {
        Torneo current = findById(id);
        boolean isOrganizer = current.getOrganizador() != null
                && actorId.equals(current.getOrganizador().getIdUsuario());
        boolean isVenueOwner = current.getLocal() != null
                && current.getLocal().getPropietario() != null
                && actorId.equals(current.getLocal().getPropietario().getIdUsuario());

        if (!isOrganizer && !isVenueOwner) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Solo el organizador o el dueño de la sede pueden eliminar este torneo.");
        }
        if (current.getEstado() == Torneo.Estado.FINALIZADO) {
            throw new IllegalStateException("No se puede eliminar un torneo finalizado.");
        }
        var inscs = inscripcionRepository.findByTorneo_IdTorneo(id, Pageable.unpaged());
        inscripcionRepository.deleteAll(inscs.getContent());
        repository.delete(current);
    }

    @Transactional
    public Torneo decideVenueApproval(Long ownerId, Long tournamentId, String decision) {
        Torneo tournament = findById(tournamentId);
        if (tournament.getLocal() == null || tournament.getLocal().getPropietario() == null
                || !ownerId.equals(tournament.getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el dueño de la sede puede decidir esta solicitud.");
        }
        if (tournament.getEstadoAprobacion() != Torneo.EstadoAprobacion.PENDIENTE) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                    "La solicitud del torneo ya fue revisada.");
        }
        boolean accepted = "ACEPTAR".equalsIgnoreCase(decision);
        if (!accepted && !"RECHAZAR".equalsIgnoreCase(decision)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "La decisión debe ser ACEPTAR o RECHAZAR.");
        }
        tournament.setEstadoAprobacion(accepted ? Torneo.EstadoAprobacion.APROBADO : Torneo.EstadoAprobacion.RECHAZADO);
        if (accepted) tournament.setEstado(Torneo.Estado.INSCRIPCIONES_ABIERTAS);
        Torneo saved = repository.save(tournament);
        notificacionRepository.save(Notificacion.builder()
                .usuarioDestino(saved.getOrganizador())
                .titulo(accepted ? "Tu torneo fue aprobado" : "Tu solicitud de torneo fue rechazada")
                .cuerpo(accepted ? "El dueño de " + saved.getLocal().getNombreComercial() + " aprobó " + saved.getNombre() + ". Ya es público."
                        : "El dueño de " + saved.getLocal().getNombreComercial() + " rechazó la solicitud para " + saved.getNombre() + ".")
                .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                .rutaNavegacion("tournaments").build());
        return saved;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> listarPorLocal(Long idLocal, Pageable pageable) {
        return repository.findByLocal_IdLocalAndEstadoAprobacionAndEstadoNot(idLocal,
                Torneo.EstadoAprobacion.APROBADO, Torneo.Estado.CANCELADO, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Torneo> listarTodosPorLocal(Long idLocal, Pageable pageable) {
        return repository.findByLocal_IdLocal(idLocal, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> listarPorOrganizador(Long idOrganizador, Pageable pageable) {
        return repository.findByOrganizador_IdUsuarioAndEstadoNot(idOrganizador, Torneo.Estado.CANCELADO, pageable);
    }

    private void validateTournament(Torneo tournament) {
        if (tournament == null || tournament.getMaxEquipos() == null || tournament.getMaxEquipos() < 2
                || tournament.getCostoInscripcion() == null || tournament.getCostoInscripcion().signum() < 0
                || tournament.getFechaInicio() == null || tournament.getFechaLimiteInscripcion() == null) {
            throw new IllegalArgumentException("Completa fechas, inscripción y límite de equipos del torneo.");
        }
        if (tournament.getFormato() == null || tournament.getModalidad() == null) {
            throw new IllegalArgumentException("Selecciona la modalidad de juego y el formato del torneo.");
        }

        int maxTeams = tournament.getMaxEquipos();
        int minimum = tournament.getMinEquipos() == null ? 2 : tournament.getMinEquipos();
        int players = tournament.getParticipantesPorEquipo() == null ? 12 : tournament.getParticipantesPorEquipo();

        // Validar límite de equipos según formato
        switch (tournament.getFormato()) {
            case ELIMINATORIA -> {
                if (!java.util.Set.of(4, 8, 16).contains(maxTeams)) {
                    throw new IllegalArgumentException("En Eliminación directa el máximo de equipos debe ser 4, 8 o 16.");
                }
            }
            case LIGA -> {
                if (maxTeams < 4 || maxTeams > 16) {
                    throw new IllegalArgumentException("En formato Liga el máximo de equipos debe estar entre 4 y 16.");
                }
            }
            case GRUPOS_Y_PLAYOFF -> {
                if (!java.util.Set.of(8, 16).contains(maxTeams)) {
                    throw new IllegalArgumentException("En Grupos y Playoffs el máximo de equipos debe ser 8 o 16.");
                }
            }
        }

        // Validar mínimo de jugadores según modalidad
        int minPlayersByModality = switch (tournament.getModalidad()) {
            case FUTBOL_5 -> 5;
            case FUTBOL_6 -> 6;
            case FUTBOL_7 -> 7;
            case FUTBOL_8 -> 8;
            case FUTBOL_11 -> 11;
        };
        if (players < minPlayersByModality) {
            throw new IllegalArgumentException("Para " + tournament.getModalidad().name().replace('_', ' ')
                    + " el límite por equipo debe ser al menos " + minPlayersByModality + " jugadores.");
        }
        if (minimum < 2 || minimum > maxTeams) {
            throw new IllegalArgumentException("El mínimo de equipos debe estar entre 2 y " + maxTeams + ".");
        }

        if (tournament.getMediosPagoInscripcion() != null && !tournament.getMediosPagoInscripcion().isBlank()) {
            java.util.Set<String> methods = java.util.Arrays.stream(tournament.getMediosPagoInscripcion().split(","))
                    .map(String::trim).map(String::toUpperCase).filter(value -> !value.isBlank()).collect(java.util.stream.Collectors.toSet());
            if (methods.isEmpty() || !java.util.Set.of("EFECTIVO", "YAPE", "PLIN").containsAll(methods)) {
                throw new IllegalArgumentException("Selecciona medios de pago válidos: efectivo, Yape o Plin.");
            }
        }
        if (tournament.getRecompensas() != null) {
            for (var reward : tournament.getRecompensas()) {
                if (reward.getTipo() == null || reward.getNombre() == null || reward.getNombre().isBlank()) {
                    throw new IllegalArgumentException("Cada recompensa necesita tipo y nombre.");
                }
                if (reward.getTipo() == com.example.apifutbol.entity.TorneoRecompensa.Tipo.EFECTIVO
                        && !Boolean.TRUE.equals(reward.getMontoAutomatico())
                        && (reward.getMonto() == null || reward.getMonto().signum() < 0)) {
                    throw new IllegalArgumentException("Indica un monto de premio válido o activa el cálculo automático.");
                }
                if (reward.getTipo() == com.example.apifutbol.entity.TorneoRecompensa.Tipo.ELECTRODOMESTICO
                        && (reward.getImagenUrl() == null || reward.getImagenUrl().isBlank())) {
                    throw new IllegalArgumentException("Agrega una imagen referencial para el premio.");
                }
                if (reward.getMonto() != null && reward.getMonto().signum() < 0) {
                    throw new IllegalArgumentException("El valor de la recompensa no puede ser negativo.");
                }
            }
        }
        LocalDateTime now = LocalDateTime.now(ZoneId.of("America/Lima"));
        if (!tournament.getFechaLimiteInscripcion().isBefore(tournament.getFechaInicio())
                || !tournament.getFechaLimiteInscripcion().isAfter(now)
                || !tournament.getFechaInicio().isAfter(now)) {
            throw new IllegalArgumentException("El cierre debe ser futuro y anterior al inicio del torneo.");
        }
    }
}
