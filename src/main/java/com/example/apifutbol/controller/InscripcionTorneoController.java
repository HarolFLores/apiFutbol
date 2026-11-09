package com.example.apifutbol.controller;

import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.service.impl.InscripcionTorneoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inscripciones-torneo")
@CrossOrigin(origins = "*")
public class InscripcionTorneoController {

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

    @PostMapping
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<InscripcionTorneo> create(@RequestBody InscripcionTorneo obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN')")
    public ResponseEntity<InscripcionTorneo> update(@PathVariable Long id, @RequestBody InscripcionTorneo obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN')")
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
}
