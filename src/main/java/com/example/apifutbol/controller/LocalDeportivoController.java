package com.example.apifutbol.controller;

import com.example.apifutbol.entity.LocalDeportivo;
import com.example.apifutbol.service.impl.LocalDeportivoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/locales-deportivos")
@CrossOrigin(origins = "*")
public class LocalDeportivoController {

    @Autowired
    private LocalDeportivoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<LocalDeportivo>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LocalDeportivo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<LocalDeportivo> create(@RequestBody LocalDeportivo obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<LocalDeportivo> update(@PathVariable Long id, @RequestBody LocalDeportivo obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propietario/{idPropietario}")
    public ResponseEntity<Page<LocalDeportivo>> listarPorPropietario(
            @PathVariable Long idPropietario,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPropietario(idPropietario, pageable));
    }
}
