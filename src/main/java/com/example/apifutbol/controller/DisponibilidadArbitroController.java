package com.example.apifutbol.controller;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import com.example.apifutbol.service.impl.DisponibilidadArbitroServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/disponibilidad-arbitro")
@CrossOrigin(origins = "*")
public class DisponibilidadArbitroController {

    @Autowired
    private DisponibilidadArbitroServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<DisponibilidadArbitro>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisponibilidadArbitro> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<DisponibilidadArbitro> create(@RequestBody DisponibilidadArbitro obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<DisponibilidadArbitro> update(@PathVariable Long id, @RequestBody DisponibilidadArbitro obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/arbitro/{idArbitro}")
    public ResponseEntity<Page<DisponibilidadArbitro>> listarPorArbitro(
            @PathVariable Long idArbitro,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorArbitro(idArbitro, pageable));
    }
}
