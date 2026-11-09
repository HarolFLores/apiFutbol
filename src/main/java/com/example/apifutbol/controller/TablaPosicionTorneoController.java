package com.example.apifutbol.controller;

import com.example.apifutbol.entity.TablaPosicionTorneo;
import com.example.apifutbol.service.impl.TablaPosicionTorneoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tabla-posiciones-torneo")
@CrossOrigin(origins = "*")
public class TablaPosicionTorneoController {

    @Autowired
    private TablaPosicionTorneoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<TablaPosicionTorneo>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{idTorneo}/{idEquipo}")
    public ResponseEntity<TablaPosicionTorneo> findById(@PathVariable Long idTorneo, @PathVariable Long idEquipo) {
        return ResponseEntity.ok(service.findById(idTorneo, idEquipo));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<TablaPosicionTorneo> create(@RequestBody TablaPosicionTorneo obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{idTorneo}/{idEquipo}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<TablaPosicionTorneo> update(@PathVariable Long idTorneo, @PathVariable Long idEquipo, @RequestBody TablaPosicionTorneo obj) {
        return ResponseEntity.ok(service.update(idTorneo, idEquipo, obj));
    }

    @DeleteMapping("/{idTorneo}/{idEquipo}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long idTorneo, @PathVariable Long idEquipo) {
        service.delete(idTorneo, idEquipo);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/torneo/{idTorneo}")
    public ResponseEntity<Page<TablaPosicionTorneo>> listarPorTorneo(
            @PathVariable Long idTorneo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorTorneo(idTorneo, pageable));
    }

    @GetMapping("/equipo/{idEquipo}")
    public ResponseEntity<Page<TablaPosicionTorneo>> listarPorEquipo(
            @PathVariable Long idEquipo,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorEquipo(idEquipo, pageable));
    }
}
