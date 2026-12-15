package com.example.apifutbol.controller;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import com.example.apifutbol.entity.PerfilArbitro;
import com.example.apifutbol.service.impl.PerfilArbitroServiceImpl;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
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
@RequestMapping("/perfiles-arbitro")
@CrossOrigin(origins = "*")
public class PerfilArbitroController {

    public record AvailabilitySlotRequest(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {}

    @Autowired
    private PerfilArbitroServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<PerfilArbitro>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    /** Filtra automáticamente árbitros con horario LIBRE y sin cruces para la fecha/hora indicada. */
    @GetMapping("/disponibles")
    public ResponseEntity<List<PerfilArbitro>> findAvailableForMatch(
            @RequestParam LocalDate fecha,
            @RequestParam LocalTime horaInicio,
            @RequestParam(defaultValue = "1") Integer duracionHoras) {
        return ResponseEntity.ok(service.findAvailableForSlot(fecha, horaInicio, duracionHoras));
    }

    /** Horarios libres futuros publicados por un árbitro específico (para el directorio). */
    @GetMapping("/{id}/disponibilidad")
    public ResponseEntity<List<DisponibilidadArbitro>> listRefereeAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(service.listAvailableSlotsForReferee(id));
    }

    /** Horarios publicados por el árbitro autenticado. */
    @GetMapping("/me/disponibilidad")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<DisponibilidadArbitro>> myAvailability(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.listAvailableSlotsForReferee(Long.valueOf(jwt.getSubject())));
    }

    /** Publicar un nuevo bloque de horario disponible. */
    @PostMapping("/me/disponibilidad")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DisponibilidadArbitro> addMyAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AvailabilitySlotRequest request) {
        DisponibilidadArbitro created = service.addAvailabilityForReferee(
                Long.valueOf(jwt.getSubject()),
                request == null ? null : request.fecha(),
                request == null ? null : request.horaInicio(),
                request == null ? null : request.horaFin()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** Eliminar un bloque de horario disponible propio. */
    @DeleteMapping("/me/disponibilidad/{idDisponibilidad}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteMyAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idDisponibilidad) {
        service.deleteAvailabilityForReferee(Long.valueOf(jwt.getSubject()), idDisponibilidad);
        return ResponseEntity.noContent().build();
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
