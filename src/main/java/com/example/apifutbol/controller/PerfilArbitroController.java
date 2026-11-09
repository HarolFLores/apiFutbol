package com.example.apifutbol.controller;

import com.example.apifutbol.entity.PerfilArbitro;
import com.example.apifutbol.service.impl.PerfilArbitroServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/perfiles-arbitro")
@CrossOrigin(origins = "*")
public class PerfilArbitroController {

    @Autowired
    private PerfilArbitroServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<PerfilArbitro>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PerfilArbitro> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<PerfilArbitro> create(@RequestBody PerfilArbitro obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<PerfilArbitro> update(@PathVariable Long id, @RequestBody PerfilArbitro obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuario/{idArbitro}")
    public ResponseEntity<Page<PerfilArbitro>> listarPorUsuario(
            @PathVariable Long idArbitro,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuario(idArbitro, pageable));
    }
}
