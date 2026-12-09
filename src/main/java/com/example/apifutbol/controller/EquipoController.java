package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.service.impl.EquipoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;
import com.example.apifutbol.service.MediaStorageService;

@RestController
@RequestMapping("/equipos")
@CrossOrigin(origins = "*")
public class EquipoController {

    public record LogoResponse(String imagenUrl) {}
    public record PlayerOption(Long idUsuario, String nombre, String foto) {}
    public record MembershipDecision(String decision) {}
    public record CapacityUpdate(Integer capacidadPlantel) {}
    public record TeamProfileUpdate(String nombre, String escudoUrl, String distrito, String descripcion,
            String formatoPreferido, Integer capacidadPlantel) {}
    public record TeamProfileResponse(Long idEquipo, String nombre, String escudoUrl, String distrito,
            String descripcion, String formatoPreferido, Integer capacidadPlantel) {}
    public record InvitationDto(Long idMiembro, Long idEquipo, String nombreEquipo, String nombreCapitan,
            String formatoPreferido, String distrito, String estadoMembresia) {}

    @Autowired
    private EquipoServiceImpl service;

    @Autowired private MediaStorageService mediaStorage;
    @Autowired private com.example.apifutbol.service.impl.EquipoJugadorInvitadoService guestService;

    public record GuestTactics(Boolean titular, java.math.BigDecimal coordX, java.math.BigDecimal coordY) {}

    @GetMapping("/{id}/invitados")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<com.example.apifutbol.entity.EquipoJugadorInvitado>> listGuests(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(guestService.list(id, Long.valueOf(jwt.getSubject())));
    }

    @PostMapping("/{id}/invitados")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.EquipoJugadorInvitado> addGuest(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody com.example.apifutbol.service.impl.EquipoJugadorInvitadoService.GuestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guestService.add(id, Long.valueOf(jwt.getSubject()), request));
    }

    @PutMapping("/{id}/invitados/{guestId}/tactica")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.EquipoJugadorInvitado> updateGuestTactics(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long guestId,
            @RequestBody GuestTactics request) {
        return ResponseEntity.ok(guestService.tactics(id, guestId, Long.valueOf(jwt.getSubject()),
                request == null ? null : new com.example.apifutbol.service.impl.EquipoJugadorInvitadoService.TacticsRequest(
                        request.titular(), request.coordX(), request.coordY())));
    }

    @DeleteMapping("/{id}/invitados/{guestId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeGuest(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @PathVariable Long guestId) {
        guestService.remove(id, guestId, Long.valueOf(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/escudo", consumes = "multipart/form-data")
    public ResponseEntity<LogoResponse> uploadLogo(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(new LogoResponse("/api/media?path=" + mediaStorage.saveTeamLogo(file)));
    }

    @GetMapping("/mis")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<Equipo>> findMine(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.findMine(Long.valueOf(jwt.getSubject())));
    }

    @GetMapping("/mis/invitaciones")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<InvitationDto>> myInvitations(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.findMyInvitations(Long.valueOf(jwt.getSubject())).stream().map(member -> {
            var team = member.getEquipo();
            var captain = team == null ? null : team.getCapitan();
            return new InvitationDto(member.getIdMiembro(), team == null ? null : team.getIdEquipo(),
                    team == null ? null : team.getNombre(), captain == null ? null
                    : (captain.getNombres() + " " + captain.getApellidos()).trim(),
                    team == null ? null : team.getFormatoPreferido(), team == null ? null : team.getDistrito(),
                    member.getEstadoMembresia() == null ? null : member.getEstadoMembresia().name());
        }).toList());
    }

    @PutMapping("/mis/invitaciones/{memberId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.MiembroEquipo> respondToInvitation(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long memberId, @RequestBody MembershipDecision decision) {
        return ResponseEntity.ok(service.respondToInvitation(Long.valueOf(jwt.getSubject()), memberId,
                decision == null ? null : decision.decision()));
    }

    @GetMapping("/jugadores")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<PlayerOption>> searchPlayers(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "search", required = false) String search) {
        return ResponseEntity.ok(service.searchPlayers(search, Long.valueOf(jwt.getSubject())).stream()
                .map(player -> new PlayerOption(player.getIdUsuario(), player.getNombre(), player.getFoto())).toList());
    }

    @PostMapping("/{id}/invitaciones/{idJugador}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.MiembroEquipo> invitePlayer(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long idJugador) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.invitePlayer(Long.valueOf(jwt.getSubject()), id, idJugador));
    }

    @PostMapping("/{id}/solicitudes")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.MiembroEquipo> requestToJoin(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.requestToJoin(Long.valueOf(jwt.getSubject()), id));
    }

    @GetMapping("/{id}/solicitudes")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<com.example.apifutbol.entity.MiembroEquipo>> pendingMemberships(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(service.pendingMemberships(Long.valueOf(jwt.getSubject()), id));
    }

    @PutMapping("/{id}/solicitudes/{memberId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<com.example.apifutbol.entity.MiembroEquipo> decideMembership(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @PathVariable Long memberId,
            @RequestBody MembershipDecision decision) {
        return ResponseEntity.ok(service.decideMembership(Long.valueOf(jwt.getSubject()), id, memberId,
                decision == null ? null : decision.decision()));
    }

    @GetMapping
    public ResponseEntity<Page<Equipo>> findAll(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "offset", required = false, defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", required = false, defaultValue = "5") int pageSize
    ) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Equipo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    public ResponseEntity<Equipo> create(@AuthenticationPrincipal Jwt jwt, @RequestBody Equipo obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createForUser(Long.valueOf(jwt.getSubject()), obj));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Equipo> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody Equipo obj) {
        return ResponseEntity.ok(service.updateOwned(Long.valueOf(jwt.getSubject()), id, obj));
    }

    @PutMapping("/{id}/perfil")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TeamProfileResponse> updateProfile(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody TeamProfileUpdate request) {
        Equipo saved = service.updateProfileOwned(Long.valueOf(jwt.getSubject()), id, request);
        return ResponseEntity.ok(new TeamProfileResponse(saved.getIdEquipo(), saved.getNombre(), saved.getEscudoUrl(),
                saved.getDistrito(), saved.getDescripcion(), saved.getFormatoPreferido(), saved.getCapacidadPlantel()));
    }

    @PutMapping("/{id}/capacidad")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Equipo> updateCapacity(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody CapacityUpdate request) {
        return ResponseEntity.ok(service.updateCapacityOwned(Long.valueOf(jwt.getSubject()), id,
                request == null ? null : request.capacidadPlantel()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.deleteOwned(Long.valueOf(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }
}
