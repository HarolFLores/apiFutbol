package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.service.impl.TorneoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/torneos")
@CrossOrigin(origins = "*")
public class TorneoController {

    @Autowired
    private TorneoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<Torneo>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Torneo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CAPITAN','ADMIN_CANCHA')")
    public ResponseEntity<Torneo> create(@RequestBody Torneo obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN','ADMIN_CANCHA')")
    public ResponseEntity<Torneo> update(@PathVariable Long id, @RequestBody Torneo obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN','ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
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
            @PathVariable Long idOrganizador,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorOrganizador(idOrganizador, pageable));
    }
}
