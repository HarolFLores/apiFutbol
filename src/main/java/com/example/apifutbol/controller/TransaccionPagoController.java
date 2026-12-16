package com.example.apifutbol.controller;

import com.example.apifutbol.entity.TransaccionPago;
import com.example.apifutbol.service.impl.TransaccionPagoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/transacciones-pago")
@CrossOrigin(origins = "*")
public class TransaccionPagoController {

    @Autowired
    private TransaccionPagoServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<TransaccionPago>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransaccionPago> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<TransaccionPago> create(@RequestBody TransaccionPago obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA','SUPERADMIN')")
    public ResponseEntity<TransaccionPago> update(@PathVariable Long id, @RequestBody TransaccionPago obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<Page<TransaccionPago>> listarPorUsuario(
            @PathVariable Long idUsuario,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorUsuario(idUsuario, pageable));
    }

    public record RefereeWithdrawRequest(BigDecimal monto, String metodoPago, String telefonoDestino) {}

    @PostMapping("/retiro-arbitro")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TransaccionPago> retirarHonorariosArbitro(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody RefereeWithdrawRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.retirarHonorariosArbitro(
                        Long.valueOf(jwt.getSubject()),
                        request == null ? null : request.monto(),
                        request == null ? null : request.metodoPago(),
                        request == null ? null : request.telefonoDestino()
                )
        );
    }

}
