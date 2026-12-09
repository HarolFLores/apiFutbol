package com.example.apifutbol.controller;

import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.service.impl.ReservaCanchaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/reservas-cancha")
@CrossOrigin(origins = "*")
public class ReservaCanchaController {
    public record ReservationDecisionRequest(String decision, String motivo) {}
    public record FinalPaymentRequest(String metodoPago) {}
    public record ReservationUserSummary(Long idUsuario, String nombre) {}
    public record OwnerReservationSummary(Long idReserva, ReservationUserSummary usuarioReserva,
            String nombreContacto, String emailContacto, String telefonoContacto,
            java.time.LocalDate fechaReserva, java.time.LocalTime horaInicio, java.time.LocalTime horaFin,
            java.math.BigDecimal montoTotal, java.math.BigDecimal montoAdelanto, String metodoPago,
            java.time.LocalDateTime fechaLimitePago, String estadoReserva, String codigoQrAcceso,
            java.time.LocalDateTime fechaCreacion) {
        static OwnerReservationSummary from(ReservaCancha reservation) {
            var user = reservation.getUsuarioReserva();
            ReservationUserSummary userSummary = user == null ? null : new ReservationUserSummary(
                    user.getIdUsuario(), (user.getNombres() == null ? "" : user.getNombres()) +
                    (user.getApellidos() == null || user.getApellidos().isBlank() ? "" : " " + user.getApellidos()));
            return new OwnerReservationSummary(reservation.getIdReserva(), userSummary,
                    reservation.getNombreContacto(), reservation.getEmailContacto(), reservation.getTelefonoContacto(),
                    reservation.getFechaReserva(), reservation.getHoraInicio(), reservation.getHoraFin(),
                    reservation.getMontoTotal(), reservation.getMontoAdelanto(),
                    reservation.getMetodoPago() == null ? null : reservation.getMetodoPago().name(),
                    reservation.getFechaLimitePago(),
                    reservation.getEstadoReserva() == null ? null : reservation.getEstadoReserva().name(),
                    reservation.getCodigoQrAcceso(), reservation.getFechaCreacion());
        }
    }

    public record ReservationAvailability(Long idReserva, java.time.LocalDate fechaReserva,
            java.time.LocalTime horaInicio, java.time.LocalTime horaFin, ReservaCancha.EstadoReserva estadoReserva) {
        static ReservationAvailability from(ReservaCancha reservation) {
            return new ReservationAvailability(reservation.getIdReserva(), reservation.getFechaReserva(),
                    reservation.getHoraInicio(), reservation.getHoraFin(), reservation.getEstadoReserva());
        }
    }

    @Autowired
    private ReservaCanchaServiceImpl service;

    @GetMapping
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<Page<ReservaCancha>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_CANCHA') or hasRole('SUPERADMIN')")
    public ResponseEntity<ReservaCancha> findById(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return ResponseEntity.ok(service.findByIdForOwner(Long.valueOf(jwt.getSubject()), id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN')")
    public ResponseEntity<ReservaCancha> create(@AuthenticationPrincipal Jwt jwt, @RequestBody ReservaCancha obj) {
        if (obj.getUsuarioReserva() == null || obj.getUsuarioReserva().getIdUsuario() == null
                || !Long.valueOf(jwt.getSubject()).equals(obj.getUsuarioReserva().getIdUsuario())) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,
                    "La reserva debe pertenecer al usuario autenticado.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PostMapping("/me/directa")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<ReservaCancha> createDirect(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ReservaCanchaServiceImpl.DirectReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createDirect(Long.valueOf(jwt.getSubject()), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<ReservaCancha> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody ReservaCancha obj) {
        return ResponseEntity.ok(service.updateOwned(Long.valueOf(jwt.getSubject()), id, obj));
    }

    @PostMapping("/{id}/pago-final")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<ReservaCancha> collectFinalBalance(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id, @RequestBody FinalPaymentRequest request) {
        return ResponseEntity.ok(service.collectFinalBalance(Long.valueOf(jwt.getSubject()), id,
                request == null ? null : request.metodoPago()));
    }

    @PostMapping("/{id}/decision-sede")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<ReservaCancha> decidePlayerReservation(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @RequestBody ReservationDecisionRequest request) {
        return ResponseEntity.ok(service.decidePlayerReservation(Long.valueOf(jwt.getSubject()), id,
                request == null ? null : request.decision(), request == null ? null : request.motivo()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO','CAPITAN','ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.deleteAuthorized(Long.valueOf(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cancha/{idCancha}")
    public ResponseEntity<Page<ReservationAvailability>> listarPorCancha(
            @PathVariable Long idCancha,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorCancha(idCancha, pageable).map(ReservationAvailability::from));
    }

    @GetMapping("/me/cancha/{idCancha}")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    @Transactional(readOnly = true)
    public ResponseEntity<Page<OwnerReservationSummary>> listarReservasPropias(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long idCancha,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(service.listarPorCanchaPropia(Long.valueOf(jwt.getSubject()), idCancha,
                PageRequest.of(pageNumber, pageSize)).map(OwnerReservationSummary::from));
    }

    @GetMapping("/usuario-reserva/{idUsuarioReserva}")
    public ResponseEntity<Page<ReservaCancha>> listarPorUsuarioReserva(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long idUsuarioReserva,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        if (!Long.valueOf(jwt.getSubject()).equals(idUsuarioReserva)) {
            throw new org.springframework.security.access.AccessDeniedException("Solo puedes consultar tus reservas.");
        }
        return ResponseEntity.ok(service.listarPorUsuarioReserva(idUsuarioReserva, pageable));
    }
}
