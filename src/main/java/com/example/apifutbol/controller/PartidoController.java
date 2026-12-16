package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.service.PartidoReservationWorkflowService;
import com.example.apifutbol.service.impl.PartidoServiceImpl;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/partidos")
@CrossOrigin(origins = "*")
public class PartidoController {

    public record LiveMatchUpdateRequest(
            String estadoPartido,
            Integer golesLocal,
            Integer golesVisitante,
            Long idJugadorMvp
    ) {}

    public record PartyDto(Long idPartido, String nombrePartido, String formato, Integer duracionHoras,
                           java.math.BigDecimal costoPorJugador, String tipoAcceso, String codigoAcceso,
                           java.time.LocalDate fechaPartido, java.time.LocalTime horaPartido, String estadoPartido,
                           String mensajeEstado, Long idReserva, String estadoReserva, Long idCancha, String nombreCancha,
                           String nombreSede, String nombreCreador, java.time.LocalTime horaFin,
                           Long idEquipoLocal, String nombreEquipoLocal, Long idEquipoVisitante, String nombreEquipoVisitante,
                           Long idCreador, Integer golesLocal, Integer golesVisitante, Long idArbitro, String nombreArbitro) {
        static PartyDto from(Partido party, boolean includePrivateCode) {
            var reservation = party.getReserva();
            var court = reservation == null ? null : reservation.getCancha();
            var arbitro = party.getArbitro();
            String nombreArbitro = null;
            if (arbitro != null && arbitro.getUsuario() != null) {
                nombreArbitro = (arbitro.getUsuario().getNombres() + " " + arbitro.getUsuario().getApellidos()).trim();
            }
            return new PartyDto(
                    party.getIdPartido(), party.getNombrePartido(), party.getFormato(), party.getDuracionHoras(),
                    party.getCostoPorJugador(), party.getTipoAcceso() == null ? "PUBLICO" : party.getTipoAcceso().name(),
                    includePrivateCode ? party.getCodigoAcceso() : null, party.getFechaPartido(), party.getHoraPartido(),
                    party.getEstadoPartido() == null ? null : party.getEstadoPartido().name(), party.getMensajeEstado(),
                    reservation == null ? null : reservation.getIdReserva(),
                    reservation == null || reservation.getEstadoReserva() == null ? null : reservation.getEstadoReserva().name(),
                    court == null ? null : court.getIdCancha(),
                    court == null ? null : court.getNombreCancha(),
                    court == null || court.getLocal() == null ? null : court.getLocal().getNombreComercial(),
                    party.getCreador() == null ? null : (party.getCreador().getNombres() + " " + party.getCreador().getApellidos()).trim(),
                    reservation == null ? null : reservation.getHoraFin(),
                    party.getEquipoLocal() == null ? null : party.getEquipoLocal().getIdEquipo(),
                    party.getEquipoLocal() == null ? null : party.getEquipoLocal().getNombre(),
                    party.getEquipoVisitante() == null ? null : party.getEquipoVisitante().getIdEquipo(),
                    party.getEquipoVisitante() == null ? null : party.getEquipoVisitante().getNombre(),
                    party.getCreador() == null ? null : party.getCreador().getIdUsuario(),
                    party.getGolesLocal() == null ? 0 : party.getGolesLocal(),
                    party.getGolesVisitante() == null ? 0 : party.getGolesVisitante(),
                    arbitro == null ? null : arbitro.getIdArbitro(),
                    nombreArbitro
            );
        }
    }

    @Autowired
    private PartidoServiceImpl service;

    @Autowired
    private PartidoReservationWorkflowService workflow;

    @Autowired
    private com.example.apifutbol.service.PartidoChallengeService challengeService;

    @GetMapping
    public ResponseEntity<Page<Partido>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findPublished(pageable));
    }

    /** Public feed used by player home and paginated match search. */
    @GetMapping("/publicados")
    public ResponseEntity<Page<PartyDto>> findPublishedUpcoming(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, Math.max(1, Math.min(pageSize, 50)));
        return ResponseEntity.ok(service.findPublished(pageable).map(party -> PartyDto.from(party, false)));
    }

    /** Public matches plus the requesting player's own private, pending or approved matches. */
    @GetMapping("/visibles")
    public ResponseEntity<Page<PartyDto>> findVisibleUpcoming(@AuthenticationPrincipal Jwt jwt,
                                                              @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
                                                              @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Long creatorId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        Pageable pageable = PageRequest.of(pageNumber, Math.max(1, Math.min(pageSize, 50)));
        return ResponseEntity.ok(service.findVisibleUpcoming(creatorId, pageable)
                .map(party -> PartyDto.from(party, creatorId != null && party.getCreador() != null
                        && creatorId.equals(party.getCreador().getIdUsuario()))));
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<PartidoReservationWorkflowService.AvailabilityResponse> availability(
            @RequestParam Long idCancha, @RequestParam LocalDate fecha,
            @RequestParam LocalTime horaInicio, @RequestParam Integer duracionHoras,
            @RequestParam(defaultValue = "FUTBOL_7") String formato) {
        return ResponseEntity.ok(workflow.availability(idCancha, fecha, horaInicio, duracionHoras, formato));
    }

    @PostMapping("/solicitudes")
    @PreAuthorize("hasAnyRole('CAPITAN','JUGADOR_CON_EQUIPO','JUGADOR_LIBRE')")
    public ResponseEntity<PartyDto> requestMatch(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestBody PartidoReservationWorkflowService.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(PartyDto.from(workflow.create(Long.valueOf(jwt.getSubject()), request), true));
    }

    @PutMapping("/{id}/estado-vivo")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PartyDto> updateLiveState(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @RequestBody LiveMatchUpdateRequest request) {
        Partido updated = service.actualizarEstadoEnVivo(
                id,
                Long.valueOf(jwt.getSubject()),
                request == null ? null : request.estadoPartido(),
                request == null ? null : request.golesLocal(),
                request == null ? null : request.golesVisitante(),
                request == null ? null : request.idJugadorMvp()
        );
        return ResponseEntity.ok(PartyDto.from(updated, false));
    }

    @PostMapping("/{id}/retos")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.service.PartidoChallengeService.ChallengeDto> requestChallenge(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody com.example.apifutbol.service.PartidoChallengeService.ChallengeRequest request) {
        var created = challengeService.request(Long.valueOf(jwt.getSubject()), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(com.example.apifutbol.service.PartidoChallengeService.ChallengeDto.from(created));
    }

    @PutMapping("/{id}/equipo-local")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Partido> assignOrganizerTeam(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                       @RequestBody com.example.apifutbol.service.PartidoChallengeService.OrganizerTeamRequest request) {
        return ResponseEntity.ok(challengeService.assignOrganizerTeam(Long.valueOf(jwt.getSubject()), id, request));
    }

    @GetMapping("/{id}/retos")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<com.example.apifutbol.service.PartidoChallengeService.ChallengeDto>> pendingChallenges(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(challengeService.pendingForOwner(Long.valueOf(jwt.getSubject()), id));
    }

    @PostMapping("/{id}/retos/{idReto}/decision")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.service.PartidoChallengeService.ChallengeDto> decideChallenge(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long idReto,
            @RequestBody com.example.apifutbol.service.PartidoChallengeService.ChallengeDecision decision) {
        var result = challengeService.decide(Long.valueOf(jwt.getSubject()), id, idReto, decision);
        return ResponseEntity.ok(com.example.apifutbol.service.PartidoChallengeService.ChallengeDto.from(result));
    }

    @GetMapping("/solicitudes-sede")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<Page<PartyDto>> ownerPending(@AuthenticationPrincipal Jwt jwt,
                                                       @RequestParam(value = "offset", defaultValue = "0") int offset,
                                                       @RequestParam(value = "limit", defaultValue = "50") int limit) {
        return ResponseEntity.ok(workflow.ownerPending(Long.valueOf(jwt.getSubject()), PageRequest.of(offset, limit))
                .map(party -> PartyDto.from(party, false)));
    }

    @PostMapping("/{id}/decision-sede")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<PartyDto> venueDecision(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                  @RequestBody PartidoReservationWorkflowService.VenueDecision decision) {
        return ResponseEntity.ok(PartyDto.from(workflow.decide(Long.valueOf(jwt.getSubject()), id, decision), false));
    }

    @PostMapping("/{id}/reprogramar")
    @PreAuthorize("hasAnyRole('CAPITAN','JUGADOR_CON_EQUIPO','JUGADOR_LIBRE')")
    public ResponseEntity<PartyDto> reschedule(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                               @RequestBody PartidoReservationWorkflowService.RescheduleRequest request) {
        return ResponseEntity.ok(PartyDto.from(workflow.reschedule(Long.valueOf(jwt.getSubject()), id, request), false));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Partido> findById(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Partido party = service.findById(id);
        Long userId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        boolean creator = userId != null && party.getCreador() != null && userId.equals(party.getCreador().getIdUsuario());
        boolean owner = userId != null && party.getReserva() != null && party.getReserva().getCancha().getLocal().getPropietario() != null
                && userId.equals(party.getReserva().getCancha().getLocal().getPropietario().getIdUsuario());
        boolean referee = userId != null && party.getArbitro() != null && userId.equals(party.getArbitro().getIdArbitro());
        boolean hidden = party.getEstadoPartido() == Partido.EstadoPartido.PENDIENTE_APROBACION
                || party.getEstadoPartido() == Partido.EstadoPartido.REPROGRAMACION_REQUERIDA
                || party.getEstadoPartido() == Partido.EstadoPartido.CANCELADO;
        if ((party.getTipoAcceso() == Partido.TipoAcceso.PRIVADO || hidden) && !creator && !owner && !referee)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado.");
        return ResponseEntity.ok(party);
    }

    @GetMapping("/{id}/resumen")
    public ResponseEntity<PartyDto> findSummary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Partido party = service.findById(id);
        Long userId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        boolean creator = userId != null && party.getCreador() != null && userId.equals(party.getCreador().getIdUsuario());
        boolean owner = userId != null && party.getReserva() != null && party.getReserva().getCancha().getLocal().getPropietario() != null
                && userId.equals(party.getReserva().getCancha().getLocal().getPropietario().getIdUsuario());
        boolean referee = userId != null && party.getArbitro() != null && userId.equals(party.getArbitro().getIdArbitro());
        boolean hidden = party.getEstadoPartido() == Partido.EstadoPartido.PENDIENTE_APROBACION
                || party.getEstadoPartido() == Partido.EstadoPartido.REPROGRAMACION_REQUERIDA
                || party.getEstadoPartido() == Partido.EstadoPartido.CANCELADO;
        if ((party.getTipoAcceso() == Partido.TipoAcceso.PRIVADO || hidden) && !creator && !owner && !referee)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado.");
        return ResponseEntity.ok(PartyDto.from(party, creator));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Partido> create(@AuthenticationPrincipal Jwt jwt, @RequestBody Partido obj) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createForCaptain(Long.valueOf(jwt.getSubject()), obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<Partido> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody Partido obj) {
        return ResponseEntity.ok(service.update(id, obj, Long.valueOf(jwt.getSubject())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/creador/{idCreador}")
    public ResponseEntity<Page<Partido>> listarPorCreador(
            @PathVariable Long idCreador,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorCreador(idCreador, pageable));
    }

    @GetMapping("/equipo-local/{idEquipoLocal}")
    public ResponseEntity<Page<Partido>> listarPorEquipoLocal(
            @PathVariable Long idEquipoLocal,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipoLocal(idEquipoLocal, pageable));
    }

    @GetMapping("/equipo/{idEquipo}/historial")
    public ResponseEntity<List<PartyDto>> historialEquipo(@PathVariable Long idEquipo) {
        var map = new java.util.LinkedHashMap<Long, Partido>();
        service.listarPorEquipoLocal(idEquipo, Pageable.unpaged()).getContent()
                .forEach(p -> map.put(p.getIdPartido(), p));
        service.listarPorEquipoVisitante(idEquipo, Pageable.unpaged()).getContent()
                .forEach(p -> map.put(p.getIdPartido(), p));
        List<PartyDto> result = map.values().stream()
                .sorted(java.util.Comparator.comparing(Partido::getFechaPartido, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                        .thenComparing(Partido::getHoraPartido, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())))
                .map(p -> PartyDto.from(p, false))
                .toList();
        return ResponseEntity.ok(result);
    }


    @GetMapping("/equipo-visitante/{idEquipoVisitante}")
    public ResponseEntity<Page<Partido>> listarPorEquipoVisitante(
            @PathVariable Long idEquipoVisitante,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipoVisitante(idEquipoVisitante, pageable));
    }

    @GetMapping("/reserva/{idReserva}")
    public ResponseEntity<Page<Partido>> listarPorReserva(
            @PathVariable Long idReserva,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorReserva(idReserva, pageable));
    }

    @GetMapping("/torneo/{idTorneo}")
    public ResponseEntity<Page<Partido>> listarPorTorneo(
            @PathVariable Long idTorneo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorTorneo(idTorneo, pageable));
    }

    @GetMapping("/arbitro/{idArbitro}")
    public ResponseEntity<Page<Partido>> listarPorArbitro(
            @PathVariable Long idArbitro,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorArbitro(idArbitro, pageable));
    }

    @GetMapping("/jugador-mvp/{idJugadorMvp}")
    public ResponseEntity<Page<Partido>> listarPorJugadorMvp(
            @PathVariable Long idJugadorMvp,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorJugadorMvp(idJugadorMvp, pageable));
    }
}
