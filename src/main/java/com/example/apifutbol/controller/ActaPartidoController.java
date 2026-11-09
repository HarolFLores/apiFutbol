package com.example.apifutbol.controller;

import com.example.apifutbol.entity.ActaPartido;
import com.example.apifutbol.service.impl.ActaPartidoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/actas-partido")
@CrossOrigin(origins = "*")
public class ActaPartidoController {

    @Autowired
    private ActaPartidoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<ActaPartido>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActaPartido> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<ActaPartido> create(@RequestBody ActaPartido obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<ActaPartido> update(@PathVariable Long id, @RequestBody ActaPartido obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ARBITRO')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/partido/{idPartido}")
    public ResponseEntity<Page<ActaPartido>> listarPorPartido(
            @PathVariable Long idPartido,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPartido(idPartido, pageable));
    }

    @GetMapping("/arbitro/{idArbitro}")
    public ResponseEntity<Page<ActaPartido>> listarPorArbitro(
            @PathVariable Long idArbitro,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorArbitro(idArbitro, pageable));
    }

    @GetMapping("/walkover-equipo/{walkoverEquipoId}")
    public ResponseEntity<Page<ActaPartido>> listarPorWalkoverEquipo(
            @PathVariable Long walkoverEquipoId,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorWalkoverEquipo(walkoverEquipoId, pageable));
    }
}
