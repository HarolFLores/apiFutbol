package com.example.apifutbol.controller;

import com.example.apifutbol.entity.ParticipanteApuesta;
import com.example.apifutbol.service.impl.ParticipanteApuestaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/participantes-apuesta")
@CrossOrigin(origins = "*")
public class ParticipanteApuestaController {

    @Autowired
    private ParticipanteApuestaServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<ParticipanteApuesta>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ParticipanteApuesta> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ParticipanteApuesta> create(@RequestBody ParticipanteApuesta obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ParticipanteApuesta> update(@PathVariable Long id, @RequestBody ParticipanteApuesta obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/apuesta/{idApuesta}")
    public ResponseEntity<Page<ParticipanteApuesta>> listarPorApuesta(
            @PathVariable Long idApuesta,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorApuesta(idApuesta, pageable));
    }

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<Page<ParticipanteApuesta>> listarPorUsuario(
            @PathVariable Long idUsuario,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuario(idUsuario, pageable));
    }
}
