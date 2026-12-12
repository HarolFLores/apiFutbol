package com.example.apifutbol.controller;

import com.example.apifutbol.entity.DesignacionArbitro;
import com.example.apifutbol.service.impl.DesignacionArbitroServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/designaciones-arbitro")
@CrossOrigin(origins = "*")
public class DesignacionArbitroController {

    public record DecisionRequest(String decision) {}

    @Autowired
    private DesignacionArbitroServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<DesignacionArbitro>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DesignacionArbitro> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CAPITAN','ARBITRO','ADMIN_CANCHA')")
    public ResponseEntity<DesignacionArbitro> create(@RequestBody DesignacionArbitro obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}/decision")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DesignacionArbitro> decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id,
            @RequestBody DecisionRequest request) {
        return ResponseEntity.ok(service.decidirDesignacion(
                id,
                Long.valueOf(jwt.getSubject()),
                request == null ? null : request.decision()
        ));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN','ARBITRO','ADMIN_CANCHA')")
    public ResponseEntity<DesignacionArbitro> update(@PathVariable Long id, @RequestBody DesignacionArbitro obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAPITAN','ARBITRO','ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/partido/{idPartido}")
    public ResponseEntity<Page<DesignacionArbitro>> listarPorPartido(
            @PathVariable Long idPartido,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPartido(idPartido, pageable));
    }

    @GetMapping("/arbitro/{idArbitro}")
    public ResponseEntity<Page<DesignacionArbitro>> listarPorArbitro(
            @PathVariable Long idArbitro,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorArbitro(idArbitro, pageable));
    }
}
