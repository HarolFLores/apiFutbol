package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.service.MediaStorageService;
import com.example.apifutbol.service.impl.EquipoServiceImpl;
import com.example.apifutbol.service.impl.TorneoServiceImpl;
import com.example.apifutbol.service.impl.TournamentLifecycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/torneos")
@CrossOrigin(origins = "*")
public class TorneoController {

    public record VenueApprovalDecision(String decision) {}

    @Autowired
    private TorneoServiceImpl service;

    @Autowired
    private LocalDeportivoRepository localRepository;

    @Autowired
    private MediaStorageService mediaStorage;

    @Autowired
    private EquipoServiceImpl equipoService;

    @Autowired
    private TournamentLifecycleService lifecycleService;

    @PostMapping(value = "/recompensas/imagen", consumes = "multipart/form-data")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.Map<String, String>> uploadRewardImage(@RequestPart("file") MultipartFile file) {
        String key = mediaStorage.saveTournamentRewardImage(file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("imagenUrl", "/api/media?path=" + key));
    }

    @GetMapping
    public ResponseEntity<Page<Torneo>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(Math.max(0, pageNumber), Math.max(1, Math.min(pageSize, 100)),
                Sort.by(Sort.Direction.DESC, "idTorneo"));
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/me/sede")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<Page<Torneo>> findMyVenueTournaments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "100") int pageSize) {
        Long ownerId = Long.valueOf(jwt.getSubject());
        Long venueId = localRepository.findFirstByPropietario_IdUsuarioAndEstadoOrderByIdLocalAsc(
                        ownerId, com.example.apifutbol.entity.LocalDeportivo.Estado.ACTIVO)
                .orElseThrow(() -> new IllegalArgumentException("No hay una sede registrada para esta cuenta."))
                .getIdLocal();
        return ResponseEntity.ok(service.listarTodosPorLocal(venueId, PageRequest.of(Math.max(0, pageNumber),
                Math.max(1, Math.min(pageSize, 100)), Sort.by(Sort.Direction.DESC, "idTorneo"))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Torneo> findById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Torneo tournament = service.findById(id);
        if (tournament.getEstadoAprobacion() != Torneo.EstadoAprobacion.APROBADO) {
            Long userId = jwt == null ? null : Long.valueOf(jwt.getSubject());
            boolean organizer = userId != null && tournament.getOrganizador() != null
                    && userId.equals(tournament.getOrganizador().getIdUsuario());
            boolean venueOwner = userId != null && tournament.getLocal() != null
                    && tournament.getLocal().getPropietario() != null
                    && userId.equals(tournament.getLocal().getPropietario().getIdUsuario());
            if (!organizer && !venueOwner) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Torneo no encontrado.");
            }
        }
        return ResponseEntity.ok(tournament);
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Torneo> create(@AuthenticationPrincipal Jwt jwt, @RequestBody Torneo obj) {
        Long userId = Long.valueOf(jwt.getSubject());
        if (obj.getOrganizador() == null || !userId.equals(obj.getOrganizador().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("El organizador debe ser tu cuenta.");
        }
        List<String> roles = jwt.getClaimAsStringList("roles");
        boolean isFieldAdmin = roles != null && roles.contains("ADMIN_CANCHA");
        boolean captainRequest = !isFieldAdmin;
        if (captainRequest && !equipoService.hasCompleteTeam(userId)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,
                    "Para crear un torneo, tu equipo debe estar completo.");
        }
        obj.setEstadoAprobacion(captainRequest ? Torneo.EstadoAprobacion.PENDIENTE : Torneo.EstadoAprobacion.APROBADO);
        if (isFieldAdmin &&
                localRepository.findFirstByPropietario_IdUsuarioAndEstadoOrderByIdLocalAsc(
                                userId, com.example.apifutbol.entity.LocalDeportivo.Estado.ACTIVO)
                        .filter(local -> obj.getLocal() != null && local.getIdLocal().equals(obj.getLocal().getIdLocal()))
                        .isEmpty()) {
            throw new org.springframework.security.access.AccessDeniedException("Solo puedes publicar torneos en tu sede.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}/decision-sede")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<Torneo> decideVenueApproval(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                      @RequestBody VenueApprovalDecision request) {
        return ResponseEntity.ok(service.decideVenueApproval(Long.valueOf(jwt.getSubject()), id,
                request == null ? null : request.decision()));
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<List<Partido>> startTournament(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {
        return ResponseEntity.ok(lifecycleService.iniciarTorneo(id, Long.valueOf(jwt.getSubject())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Torneo> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody Torneo obj) {
        Long actorId = Long.valueOf(jwt.getSubject());
        boolean fieldAdmin = jwt.getClaimAsStringList("roles") != null && jwt.getClaimAsStringList("roles").contains("ADMIN_CANCHA");
        return ResponseEntity.ok(service.updateOwned(actorId, id, obj, fieldAdmin));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        Long actorId = Long.valueOf(jwt.getSubject());
        boolean fieldAdmin = jwt.getClaimAsStringList("roles") != null && jwt.getClaimAsStringList("roles").contains("ADMIN_CANCHA");
        service.cancelOwned(actorId, id, fieldAdmin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/local/{idLocal}")
    public ResponseEntity<Page<Torneo>> listarPorLocal(
            @PathVariable Long idLocal,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorLocal(idLocal, pageable));
    }

    @GetMapping("/organizador/{idOrganizador}")
    public ResponseEntity<Page<Torneo>> listarPorOrganizador(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idOrganizador,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        if (jwt == null || !Long.valueOf(jwt.getSubject()).equals(idOrganizador)) {
            throw new org.springframework.security.access.AccessDeniedException("Solo puedes consultar los torneos que organizas.");
        }
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorOrganizador(idOrganizador, pageable));
    }
}
