package com.example.apifutbol.controller;

import com.example.apifutbol.entity.EventoPartido;
import com.example.apifutbol.service.impl.EventoPartidoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/eventos-partido")
@CrossOrigin(origins = "*")
public class EventoPartidoController {

    @Autowired
    private EventoPartidoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<EventoPartido>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventoPartido> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ARBITRO','ADMIN_CANCHA','CAPITAN')")
    public ResponseEntity<EventoPartido> create(@RequestBody EventoPartido obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO','ADMIN_CANCHA','CAPITAN')")
    public ResponseEntity<EventoPartido> update(@PathVariable Long id, @RequestBody EventoPartido obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO','ADMIN_CANCHA','CAPITAN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/partido/{idPartido}")
    public ResponseEntity<Page<EventoPartido>> listarPorPartido(
            @PathVariable Long idPartido,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "50") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPartido(idPartido, pageable));
    }

    @GetMapping("/equipo/{idEquipo}")
    public ResponseEntity<Page<EventoPartido>> listarPorEquipo(
            @PathVariable Long idEquipo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipo(idEquipo, pageable));
    }

    @GetMapping("/jugador-principal/{idJugadorPrincipal}")
    public ResponseEntity<Page<EventoPartido>> listarPorJugadorPrincipal(
            @PathVariable Long idJugadorPrincipal,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorJugadorPrincipal(idJugadorPrincipal, pageable));
    }

    @GetMapping("/jugador-secundario/{idJugadorSecundario}")
    public ResponseEntity<Page<EventoPartido>> listarPorJugadorSecundario(
            @PathVariable Long idJugadorSecundario,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorJugadorSecundario(idJugadorSecundario, pageable));
    }
}
