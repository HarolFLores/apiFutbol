package com.example.apifutbol.controller;

import com.example.apifutbol.entity.MiembroEquipo;
import com.example.apifutbol.service.impl.MiembroEquipoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/miembros-equipo")
@CrossOrigin(origins = "*")
public class MiembroEquipoController {

    @Autowired
    private MiembroEquipoServiceImpl service;

    @GetMapping("/equipo/{idEquipo}")
    public ResponseEntity<List<MiembroEquipo>> listarPorEquipo(@PathVariable Long idEquipo) {
        return ResponseEntity.ok(service.listarPorEquipo(idEquipo));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MiembroEquipo> agregar(@AuthenticationPrincipal Jwt jwt, @RequestBody MiembroEquipo miembro) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.agregarJugadorAEquipo(miembro, Long.valueOf(jwt.getSubject())));
    }

    @PatchMapping("/{id}/coordenadas")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MiembroEquipo> actualizarCoordenadas(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestParam BigDecimal coordX,
            @RequestParam BigDecimal coordY) {
        return ResponseEntity.ok(service.actualizarCoordenadas(id, coordX, coordY, Long.valueOf(jwt.getSubject())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> eliminar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.eliminarMiembro(id, Long.valueOf(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<MiembroEquipo> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MiembroEquipo> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody MiembroEquipo obj) {
        return ResponseEntity.ok(service.update(id, obj, Long.valueOf(jwt.getSubject())));
    }
}
