package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.service.impl.PartidoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/partidos")
@CrossOrigin(origins = "*")
public class PartidoController {

    @Autowired
    private PartidoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<Partido>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Partido> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<Partido> create(@RequestBody Partido obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<Partido> update(@PathVariable Long id, @RequestBody Partido obj) {
        return ResponseEntity.ok(service.update(id, obj));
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
