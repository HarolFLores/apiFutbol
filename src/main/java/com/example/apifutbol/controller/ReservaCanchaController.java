package com.example.apifutbol.controller;

import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.service.impl.ReservaCanchaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reservas-cancha")
@CrossOrigin(origins = "*")
public class ReservaCanchaController {

    @Autowired
    private ReservaCanchaServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<ReservaCancha>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservaCancha> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ReservaCancha> create(@RequestBody ReservaCancha obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<ReservaCancha> update(@PathVariable Long id, @RequestBody ReservaCancha obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN','ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cancha/{idCancha}")
    public ResponseEntity<Page<ReservaCancha>> listarPorCancha(
            @PathVariable Long idCancha,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorCancha(idCancha, pageable));
    }

    @GetMapping("/usuario-reserva/{idUsuarioReserva}")
    public ResponseEntity<Page<ReservaCancha>> listarPorUsuarioReserva(
            @PathVariable Long idUsuarioReserva,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuarioReserva(idUsuarioReserva, pageable));
    }
}
