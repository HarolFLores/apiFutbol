package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.service.impl.NotificacionServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/notificaciones")
@CrossOrigin(origins = "*")
public class NotificacionController {

    @Autowired
    private NotificacionServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<Notificacion>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Notificacion> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Notificacion> create(@RequestBody Notificacion obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Notificacion> update(@PathVariable Long id, @RequestBody Notificacion obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuario-destino/{idUsuarioDestino}")
    public ResponseEntity<Page<Notificacion>> listarPorUsuarioDestino(
            @PathVariable Long idUsuarioDestino,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuarioDestino(idUsuarioDestino, pageable));
    }

    @GetMapping("/mis")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<Notificacion>> listarMisNotificaciones(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "50") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuarioDestino(Long.valueOf(jwt.getSubject()), pageable));
    }

    @PutMapping("/{id}/leer")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Notificacion> marcarComoLeida(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {
        return ResponseEntity.ok(service.marcarComoLeida(Long.valueOf(jwt.getSubject()), id));
    }

    @PutMapping("/mis/leer-todas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<java.util.Map<String, Integer>> marcarAvisosComoLeidos(
            @AuthenticationPrincipal Jwt jwt) {
        int actualizadas = service.marcarAvisosComoLeidos(Long.valueOf(jwt.getSubject()));
        return ResponseEntity.ok(java.util.Map.of("actualizadas", actualizadas));
    }
}
