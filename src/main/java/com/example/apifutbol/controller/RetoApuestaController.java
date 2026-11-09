package com.example.apifutbol.controller;

import com.example.apifutbol.entity.RetoApuesta;
import com.example.apifutbol.service.impl.RetoApuestaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/retos-apuestas")
@CrossOrigin(origins = "*")
public class RetoApuestaController {

    @Autowired
    private RetoApuestaServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<RetoApuesta>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RetoApuesta> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<RetoApuesta> create(@RequestBody RetoApuesta obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<RetoApuesta> update(@PathVariable Long id, @RequestBody RetoApuesta obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/partido/{idPartido}")
    public ResponseEntity<Page<RetoApuesta>> listarPorPartido(
            @PathVariable Long idPartido,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPartido(idPartido, pageable));
    }

    @GetMapping("/creador/{idCreador}")
    public ResponseEntity<Page<RetoApuesta>> listarPorCreador(
            @PathVariable Long idCreador,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorCreador(idCreador, pageable));
    }
}
