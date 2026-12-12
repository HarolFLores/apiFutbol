package com.example.apifutbol.controller;

import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.service.impl.InscripcionTorneoServiceImpl;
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
@RequestMapping("/inscripciones-torneo")
@CrossOrigin(origins = "*")
public class InscripcionTorneoController {

    public record DecisionRequest(String decision) {}
    public record EnrollmentRequest(Long idTorneo, Long idEquipo) {}

    @Autowired
    private InscripcionTorneoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<InscripcionTorneo>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InscripcionTorneo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/mis")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.List<InscripcionTorneo>> mine(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.findMineByTeamMembership(Long.valueOf(jwt.getSubject())));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InscripcionTorneo> create(@AuthenticationPrincipal Jwt jwt, @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.requestEnrollment(
                Long.valueOf(jwt.getSubject()), request.idTorneo(), request.idEquipo()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InscripcionTorneo> update(@PathVariable Long id, @RequestBody InscripcionTorneo obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/torneo/{idTorneo}")
    public ResponseEntity<Page<InscripcionTorneo>> listarPorTorneo(
            @PathVariable Long idTorneo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorTorneo(idTorneo, pageable));
    }

    @GetMapping("/equipo/{idEquipo}")
    public ResponseEntity<Page<InscripcionTorneo>> listarPorEquipo(
            @PathVariable Long idEquipo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipo(idEquipo, pageable));
    }

    @PutMapping("/{id}/decision")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<InscripcionTorneo> decidir(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable Long id,
                                                     @RequestBody DecisionRequest request) {
        return ResponseEntity.ok(service.decidirInscripcion(id, Long.valueOf(jwt.getSubject()), request.decision()));
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<java.util.Map<String, String>> handleStatusException(
            org.springframework.web.server.ResponseStatusException ex) {
        String reason = ex.getReason() != null ? ex.getReason() : "Conflicto en la solicitud.";
        return ResponseEntity.status(ex.getStatusCode())
                .body(java.util.Map.of("message", reason));
    }
}
