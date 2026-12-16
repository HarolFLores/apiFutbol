package com.example.apifutbol.controller;

import com.example.apifutbol.entity.ResenaPostPartido;
import com.example.apifutbol.service.impl.ResenaPostPartidoServiceImpl;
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

@RestController
@RequestMapping("/resenas-post-partido")
@CrossOrigin(origins = "*")
public class ResenaPostPartidoController {

    @Autowired
    private ResenaPostPartidoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<ResenaPostPartido>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResenaPostPartido> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ResenaPostPartido> create(@RequestBody ResenaPostPartido obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ResenaPostPartido> update(@PathVariable Long id, @RequestBody ResenaPostPartido obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/partido/{idPartido}")
    public ResponseEntity<Page<ResenaPostPartido>> listarPorPartido(
            @PathVariable Long idPartido,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPartido(idPartido, pageable));
    }

    @GetMapping("/evaluador/{idEvaluador}")
    public ResponseEntity<Page<ResenaPostPartido>> listarPorEvaluador(
            @PathVariable Long idEvaluador,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEvaluador(idEvaluador, pageable));
    }

    @GetMapping("/arbitro-evaluado/{idArbitroEvaluado}")
    public ResponseEntity<Page<ResenaPostPartido>> listarPorArbitroEvaluado(
            @PathVariable Long idArbitroEvaluado,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorArbitroEvaluado(idArbitroEvaluado, pageable));
    }

    @GetMapping("/cancha-evaluada/{idCanchaEvaluada}")
    public ResponseEntity<Page<ResenaPostPartido>> listarPorCanchaEvaluada(
            @PathVariable Long idCanchaEvaluada,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorCanchaEvaluada(idCanchaEvaluada, pageable));
    }

    @GetMapping("/equipo-rival-evaluado/{idEquipoRivalEvaluado}")
    public ResponseEntity<Page<ResenaPostPartido>> listarPorEquipoRivalEvaluado(
            @PathVariable Long idEquipoRivalEvaluado,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipoRivalEvaluado(idEquipoRivalEvaluado, pageable));
    }

    public record RateRefereeRequest(Long idPartido, Long idArbitro, Byte puntuacion, String comentario) {}

    @PostMapping("/calificar-arbitro")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ResenaPostPartido> calificarArbitro(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody RateRefereeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.calificarArbitro(
                        Long.valueOf(jwt.getSubject()),
                        request == null ? null : request.idPartido(),
                        request == null ? null : request.idArbitro(),
                        request == null ? null : request.puntuacion(),
                        request == null ? null : request.comentario()
                )
        );
    }

}
