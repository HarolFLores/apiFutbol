package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.ReservationEmailService;
import com.example.apifutbol.service.ReservaCanchaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

@Service
public class ReservaCanchaServiceImpl implements ReservaCanchaService {
    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");

    @Autowired
    private ReservaCanchaRepository repository;

    @Autowired
    private CanchaRepository canchaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservationEmailService emailService;

    @Autowired
    private com.example.apifutbol.repository.PartidoRepository partidoRepository;

    @Autowired
    private com.example.apifutbol.service.PartidoReservationWorkflowService partidoWorkflow;

    @Autowired
    private com.example.apifutbol.repository.NotificacionRepository notificacionRepository;

    @Autowired
    private com.example.apifutbol.repository.TurnoCanchaRepository turnoCanchaRepository;

    public record DirectReservationRequest(Long idCancha, String nombreContacto, String emailContacto,
            String telefonoContacto, java.time.LocalDate fechaReserva, java.time.LocalTime horaInicio,
            java.time.LocalTime horaFin, BigDecimal montoTotal, BigDecimal montoAdelanto,
            ReservaCancha.MetodoPago metodoPago, Integer horasAntesCancelar) {}

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public ReservaCancha findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ReservaCancha no encontrado."));
    }

    @Transactional(readOnly = true)
    public ReservaCancha findByIdForOwner(Long ownerId, Long reservationId) {
        ReservaCancha reservation = findById(reservationId);
        if (reservation.getCancha().getLocal().getPropietario() == null
                || !ownerId.equals(reservation.getCancha().getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes consultar una reserva ajena.");
        }
        return reservation;
    }

    @Transactional
    @Override
    public ReservaCancha create(ReservaCancha obj) {
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        if (obj.getUsuarioReserva() == null || obj.getUsuarioReserva().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioReserva.");
        }
        if (obj.getUsuarioReserva() != null) {
            obj.setUsuarioReserva(usuarioRepository.findById(obj.getUsuarioReserva().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioReserva con el ID indicado.")));
        }
        obj.setIdReserva(null);
        obj.setFechaCreacion(nowLima());
        validateReservationWindow(obj.getFechaReserva(), obj.getHoraInicio(), obj.getHoraFin());
        obj.setNombreContacto(obj.getUsuarioReserva().getNombres() + " " + obj.getUsuarioReserva().getApellidos());
        obj.setEmailContacto(obj.getUsuarioReserva().getEmail());
        obj.setTelefonoContacto(obj.getUsuarioReserva().getTelefono());
        obj.setMetodoPago(obj.getMetodoPago() == null ? ReservaCancha.MetodoPago.EFECTIVO : obj.getMetodoPago());
        obj.setFechaLimitePago(deadline(obj.getFechaReserva(), obj.getHoraInicio(), 2));
        ensureNoOverlap(obj.getCancha().getIdCancha(), obj.getFechaReserva(), obj.getHoraInicio(), obj.getHoraFin(), null);
        obj.setEstadoReserva(ReservaCancha.EstadoReserva.PENDIENTE_APROBACION);
        ReservaCancha saved = repository.save(obj);
        var owner = saved.getCancha().getLocal().getPropietario();
        if (owner != null) {
            notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                    .usuarioDestino(owner).titulo("Nueva solicitud de reserva")
                    .cuerpo(saved.getNombreContacto() + " solicita " + saved.getCancha().getNombreCancha()
                            + " el " + saved.getFechaReserva() + " de " + saved.getHoraInicio() + " a " + saved.getHoraFin() + ".")
                    .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.RESERVA_CONFIRMADA)
                    .rutaNavegacion("reservas/solicitudes").leido(false).fechaCreacion(nowLima()).build());
        }
        emailService.sendStatus(saved, "Recibimos tu solicitud de reserva. El dueño de la sede debe aceptarla antes de confirmarla.");
        return saved;
    }

    @Transactional
    public ReservaCancha decidePlayerReservation(Long ownerId, Long reservationId, String decision, String reason) {
        ReservaCancha reservation = findByIdForOwner(ownerId, reservationId);
        // Party reservations have their own state machine. Delegate before checking the
        // reservation enum: once a party decision succeeds, the reservation state is
        // updated as part of that workflow and a retry must report the party result.
        var party = partidoRepository.findFirstByReserva_IdReserva(reservationId);
        if (party.isPresent()) {
            partidoWorkflow.decide(ownerId, party.get().getIdPartido(),
                    new com.example.apifutbol.service.PartidoReservationWorkflowService.VenueDecision(decision, reason));
            return repository.save(reservation);
        }
        if (reservation.getEstadoReserva() != ReservaCancha.EstadoReserva.PENDIENTE_APROBACION) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "La solicitud ya fue resuelta.");
        }
        if ("ACEPTAR".equalsIgnoreCase(decision)) {
            reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CONFIRMADA);
            emailService.sendStatus(reservation, "El dueño de la sede aceptó tu reserva.");
            notifyReservationCustomer(reservation, "Reserva confirmada", "El dueño aceptó tu reserva para "
                    + reservation.getFechaReserva() + " de " + reservation.getHoraInicio() + " a " + reservation.getHoraFin() + ".");
        } else if ("RECHAZAR".equalsIgnoreCase(decision)) {
            reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CANCELADA);
            String message = reason == null || reason.isBlank() ? "El dueño de la sede no pudo aceptar ese horario." : reason;
            emailService.sendStatus(reservation, message);
            notifyReservationCustomer(reservation, "Reserva no aceptada", message);
        } else {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Decisión no válida. Usa ACEPTAR o RECHAZAR.");
        }
        return repository.save(reservation);
    }

    private void notifyReservationCustomer(ReservaCancha reservation, String title, String message) {
        if (reservation.getUsuarioReserva() == null) return;
        notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                .usuarioDestino(reservation.getUsuarioReserva()).titulo(title).cuerpo(message)
                .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.RESERVA_CONFIRMADA)
                .rutaNavegacion("reservas/mis-reservas").leido(false).fechaCreacion(nowLima()).build());
    }

    @Transactional
    public ReservaCancha createDirect(Long ownerId, DirectReservationRequest request) {
        if (request == null || request.idCancha() == null || request.fechaReserva() == null
                || request.horaInicio() == null || request.horaFin() == null
                || request.montoTotal() == null || request.montoTotal().signum() <= 0
                || request.montoAdelanto() == null || request.montoAdelanto().signum() < 0
                || request.montoAdelanto().compareTo(request.montoTotal()) > 0
                || request.nombreContacto() == null || request.nombreContacto().isBlank()
                || request.emailContacto() == null || !request.emailContacto().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Completa nombre, correo, fecha, hora y datos de pago válidos.");
        }
        var court = canchaRepository.findByIdForUpdate(request.idCancha())
                .orElseThrow(() -> new IllegalArgumentException("No existe la cancha indicada."));
        if (court.getLocal().getPropietario() == null
                || !ownerId.equals(court.getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo puedes reservar una cancha de tu sede.");
        }
        List<com.example.apifutbol.entity.Partido> displacedPartyRequests = releaseOverlappingPendingPartyRequests(court, request.fechaReserva(), request.horaInicio(), request.horaFin());
        ensureNoOverlap(court.getIdCancha(), request.fechaReserva(), request.horaInicio(), request.horaFin(), null);
        int hours = request.horasAntesCancelar() == null ? 2 : Math.max(1, Math.min(24, request.horasAntesCancelar()));
        validateReservationWindow(request.fechaReserva(), request.horaInicio(), request.horaFin());
        LocalDateTime paymentDeadline = deadline(request.fechaReserva(), request.horaInicio(), hours);
        if (!atLeastHalfPaid(request.montoTotal(), request.montoAdelanto()) && !paymentDeadline.isAfter(nowLima())) {
            throw new IllegalArgumentException("El plazo para pagar el adelanto debe quedar antes del inicio de la reserva.");
        }
        ReservaCancha reservation = ReservaCancha.builder()
                .cancha(court)
                .nombreContacto(request.nombreContacto().trim())
                .emailContacto(request.emailContacto().trim().toLowerCase())
                .telefonoContacto(request.telefonoContacto() == null ? null : request.telefonoContacto().trim())
                .fechaReserva(request.fechaReserva())
                .horaInicio(request.horaInicio())
                .horaFin(request.horaFin())
                .montoTotal(request.montoTotal())
                .montoAdelanto(request.montoAdelanto())
                .metodoPago(request.metodoPago() == null ? ReservaCancha.MetodoPago.EFECTIVO : request.metodoPago())
                .fechaLimitePago(paymentDeadline)
                .estadoReserva(atLeastHalfPaid(request.montoTotal(), request.montoAdelanto())
                        ? ReservaCancha.EstadoReserva.CONFIRMADA : ReservaCancha.EstadoReserva.PENDIENTE_PAGO)
                .fechaCreacion(nowLima())
                .build();
        ReservaCancha saved = repository.save(reservation);
        emailService.sendStatus(saved, "El administrador de la sede registró tu reserva.");
        for (var party : displacedPartyRequests) {
            var oldRequest = party.getReserva();
            String alternatives = nearbyAlternatives(oldRequest.getCancha(), oldRequest.getFechaReserva(), oldRequest.getHoraInicio(), party.getDuracionHoras());
            party.setMensajeEstado("La sede recibió una reserva presencial para ese horario." + alternatives);
            partidoRepository.save(party);
            String message = "La cancha se reservó de manera presencial. " + alternatives;
            notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                    .usuarioDestino(party.getCreador()).titulo("Cancha ocupada presencialmente").cuerpo(message)
                    .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.RESERVA_CONFIRMADA)
                    .rutaNavegacion("match_detail/" + party.getIdPartido()).leido(false).build());
            emailService.sendStatus(oldRequest, message);
        }
        return saved;
    }

    @Transactional
    @Override
    public ReservaCancha update(Long id, ReservaCancha obj) {
        ReservaCancha existente = this.findById(id);
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        if (obj.getUsuarioReserva() != null && obj.getUsuarioReserva().getIdUsuario() != null) {
            obj.setUsuarioReserva(usuarioRepository.findById(obj.getUsuarioReserva().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioReserva con el ID indicado.")));
        }
        validateReservationWindow(obj.getFechaReserva(), obj.getHoraInicio(), obj.getHoraFin());
        if (obj.getMontoTotal() == null || obj.getMontoAdelanto() == null
                || obj.getMontoTotal().signum() <= 0 || obj.getMontoAdelanto().signum() < 0
                || obj.getMontoAdelanto().compareTo(obj.getMontoTotal()) > 0) {
            throw new IllegalArgumentException("Los montos de la reserva no son válidos.");
        }
        if (obj.getEstadoReserva() == ReservaCancha.EstadoReserva.CONFIRMADA
                && !atLeastHalfPaid(obj.getMontoTotal(), obj.getMontoAdelanto())) {
            throw new IllegalArgumentException("La reserva se confirma al registrar al menos 50% de adelanto.");
        }
        ensureNoOverlap(obj.getCancha().getIdCancha(), obj.getFechaReserva(), obj.getHoraInicio(), obj.getHoraFin(), id);
        ReservaCancha.EstadoReserva oldStatus = existente.getEstadoReserva();
        boolean detailsChanged = !Objects.equals(existente.getFechaReserva(), obj.getFechaReserva())
                || !Objects.equals(existente.getHoraInicio(), obj.getHoraInicio())
                || !Objects.equals(existente.getHoraFin(), obj.getHoraFin())
                || !Objects.equals(existente.getMontoTotal(), obj.getMontoTotal())
                || !Objects.equals(existente.getMontoAdelanto(), obj.getMontoAdelanto())
                || !Objects.equals(existente.getMetodoPago(), obj.getMetodoPago())
                || !Objects.equals(existente.getNombreContacto(), obj.getNombreContacto())
                || !Objects.equals(existente.getEmailContacto(), obj.getEmailContacto())
                || !Objects.equals(existente.getTelefonoContacto(), obj.getTelefonoContacto());
        existente.setCancha(obj.getCancha());
        existente.setUsuarioReserva(obj.getUsuarioReserva());
        existente.setFechaReserva(obj.getFechaReserva());
        existente.setHoraInicio(obj.getHoraInicio());
        existente.setHoraFin(obj.getHoraFin());
        existente.setMontoTotal(obj.getMontoTotal());
        existente.setMontoAdelanto(obj.getMontoAdelanto());
        existente.setEstadoReserva(obj.getEstadoReserva());
        if (existente.getEstadoReserva() == ReservaCancha.EstadoReserva.PENDIENTE_PAGO
                && atLeastHalfPaid(existente.getMontoTotal(), existente.getMontoAdelanto())) {
            existente.setEstadoReserva(ReservaCancha.EstadoReserva.CONFIRMADA);
        }
        if (obj.getCodigoQrAcceso() != null) existente.setCodigoQrAcceso(obj.getCodigoQrAcceso());
        existente.setNombreContacto(obj.getNombreContacto());
        existente.setEmailContacto(obj.getEmailContacto());
        existente.setTelefonoContacto(obj.getTelefonoContacto());
        existente.setMetodoPago(obj.getMetodoPago());
        existente.setFechaLimitePago(obj.getFechaLimitePago());
        ReservaCancha saved = repository.save(existente);
        if (saved.getEstadoReserva() != oldStatus) {
            emailService.sendStatus(saved,
                    "El estado de tu reserva cambió a " + saved.getEstadoReserva().name().replace('_', ' ') + ".");
        } else if (detailsChanged) {
            emailService.sendStatus(saved, "La sede actualizó los datos de tu reserva.");
        }
        return saved;
    }

    private List<com.example.apifutbol.entity.Partido> releaseOverlappingPendingPartyRequests(com.example.apifutbol.entity.Cancha court,
            java.time.LocalDate date, java.time.LocalTime start, java.time.LocalTime end) {
        List<ReservaCancha> overlaps = repository.findByCancha_IdCanchaAndFechaReservaAndEstadoReservaNot(
                court.getIdCancha(), date, ReservaCancha.EstadoReserva.CANCELADA);
        List<com.example.apifutbol.entity.Partido> displaced = new java.util.ArrayList<>();
        for (ReservaCancha reservation : overlaps) {
            boolean overlapsWindow = start.isBefore(reservation.getHoraFin()) && end.isAfter(reservation.getHoraInicio());
            if (!overlapsWindow || reservation.getEstadoReserva() != ReservaCancha.EstadoReserva.PENDIENTE_APROBACION) continue;
            partidoRepository.findFirstByReserva_IdReserva(reservation.getIdReserva()).ifPresent(party -> {
                if (party.getEstadoPartido() != com.example.apifutbol.entity.Partido.EstadoPartido.PENDIENTE_APROBACION) return;
                reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CANCELADA);
                party.setEstadoPartido(com.example.apifutbol.entity.Partido.EstadoPartido.REPROGRAMACION_REQUERIDA);
                party.setMensajeEstado("La sede recibió una reserva presencial para ese horario. Calculando horarios cercanos disponibles…");
                repository.save(reservation);
                partidoRepository.save(party);
                displaced.add(party);
            });
        }
        return displaced;
    }

    private String nearbyAlternatives(com.example.apifutbol.entity.Cancha court, java.time.LocalDate date,
            java.time.LocalTime requested, Integer durationHours) {
        if (durationHours == null || durationHours < 1) return " Prueba otra fecha o cancha.";
        List<java.time.LocalTime> options = new java.util.ArrayList<>();
        for (int minutes = 30; minutes <= 120 && options.size() < 4; minutes += 30) {
            java.time.LocalTime start = requested.plusMinutes(minutes);
            java.time.LocalTime end = start.plusHours(durationHours);
            if (!end.isAfter(start)) continue;
            byte day = (byte) date.getDayOfWeek().getValue();
            boolean inShift = turnoCanchaRepository.findByCancha_IdCanchaAndDiaSemanaAndDisponibleTrue(court.getIdCancha(), day).stream()
                    .anyMatch(shift -> !start.isBefore(shift.getHoraInicio()) && !end.isAfter(shift.getHoraFin()));
            if (!inShift) continue;
            boolean occupied = repository.findByCancha_IdCanchaAndFechaReservaAndEstadoReservaNot(court.getIdCancha(), date, ReservaCancha.EstadoReserva.CANCELADA).stream()
                    .anyMatch(reservation -> start.isBefore(reservation.getHoraFin()) && end.isAfter(reservation.getHoraInicio()));
            if (!occupied) options.add(start);
        }
        if (options.isEmpty()) return " No encontramos horarios libres durante las próximas 2 horas. Prueba otra fecha o cancha.";
        return " Horarios libres cercanos: " + options.stream().map(time -> time.toString()).reduce((a, b) -> a + ", " + b).orElse("") + ".";
    }

    @Transactional
    public ReservaCancha updateOwned(Long ownerId, Long id, ReservaCancha obj) {
        ReservaCancha current = findById(id);
        if (current.getCancha().getLocal().getPropietario() == null
                || !ownerId.equals(current.getCancha().getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes modificar una reserva ajena.");
        }
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null
                || !ownerId.equals(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .map(court -> court.getLocal().getPropietario().getIdUsuario()).orElse(null))) {
            throw new org.springframework.security.access.AccessDeniedException("La reserva debe permanecer en una cancha de tu sede.");
        }
        return update(id, obj);
    }

    @Transactional
    public ReservaCancha collectFinalBalance(Long ownerId, Long reservationId, String paymentMethod) {
        ReservaCancha reservation = findByIdForOwner(ownerId, reservationId);
        if (reservation.getEstadoReserva() != ReservaCancha.EstadoReserva.CONFIRMADA) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "El pago final requiere una reserva confirmada.");
        }
        ReservaCancha.MetodoPago method;
        try {
            method = ReservaCancha.MetodoPago.valueOf(paymentMethod == null ? "" : paymentMethod.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Selecciona Yape, Plin o efectivo.");
        }
        if (reservation.getMontoTotal() == null || reservation.getMontoTotal().signum() <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "La reserva no tiene un monto total válido.");
        }
        if (reservation.getMontoAdelanto() == null || reservation.getMontoAdelanto().compareTo(reservation.getMontoTotal()) < 0) {
            reservation.setMontoAdelanto(reservation.getMontoTotal());
            reservation.setMetodoPago(method);
            return repository.save(reservation);
        }
        return reservation;
    }

    @Scheduled(fixedDelayString = "${app.reservations.expiry-check-ms:300000}")
    @Transactional
    public void cancelUnpaidReservations() {
        List<ReservaCancha> due = repository.findByEstadoReservaAndFechaLimitePagoLessThanEqual(
                ReservaCancha.EstadoReserva.PENDIENTE_PAGO, nowLima());
        for (ReservaCancha reservation : due) {
            reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CANCELADA);
            emailService.sendStatus(reservation, "La reserva se canceló porque no registramos el adelanto antes del plazo indicado.");
        }
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ReservaCancha existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional
    public void deleteAuthorized(Long actorId, Long reservationId) {
        ReservaCancha reservation = findById(reservationId);
        boolean owner = reservation.getCancha().getLocal().getPropietario() != null
                && actorId.equals(reservation.getCancha().getLocal().getPropietario().getIdUsuario());
        boolean customer = reservation.getUsuarioReserva() != null
                && actorId.equals(reservation.getUsuarioReserva().getIdUsuario());
        if (!owner && !customer) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes eliminar esta reserva.");
        }
        repository.delete(reservation);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> listarPorCancha(Long idCancha, Pageable pageable) {
        return repository.findByCancha_IdCancha(idCancha, pageable);
    }

    @Transactional(readOnly = true)
    public Page<ReservaCancha> listarPorCanchaPropia(Long ownerId, Long courtId, Pageable pageable) {
        var court = canchaRepository.findById(courtId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la cancha indicada."));
        if (court.getLocal().getPropietario() == null
                || !ownerId.equals(court.getLocal().getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes consultar reservas de otra sede.");
        }
        return repository.findByCancha_IdCancha(courtId, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> listarPorUsuarioReserva(Long idUsuarioReserva, Pageable pageable) {
        return repository.findByUsuarioReserva_IdUsuario(idUsuarioReserva, pageable);
    }

    private LocalDateTime deadline(java.time.LocalDate date, java.time.LocalTime start, int hoursBefore) {
        return LocalDateTime.of(date, start).minusHours(hoursBefore);
    }

    private LocalDateTime nowLima() { return LocalDateTime.now(LIMA_ZONE); }

    private boolean atLeastHalfPaid(BigDecimal total, BigDecimal advance) {
        return total != null && advance != null && advance.compareTo(total.multiply(new BigDecimal("0.50"))) >= 0;
    }

    private void validateReservationWindow(java.time.LocalDate date, java.time.LocalTime start, java.time.LocalTime end) {
        if (date == null || start == null || end == null || !end.isAfter(start)
                || LocalDateTime.of(date, start).isBefore(nowLima())) {
            throw new IllegalArgumentException("La fecha y hora deben ser futuras y la hora final posterior a la inicial.");
        }
    }

    private void ensureNoOverlap(Long courtId, java.time.LocalDate date, java.time.LocalTime start,
            java.time.LocalTime end, Long ignoredId) {
        if (!end.isAfter(start)) throw new IllegalArgumentException("La hora final debe ser posterior a la inicial.");
        boolean conflict = repository.findByCancha_IdCanchaAndFechaReservaAndEstadoReservaNot(
                        courtId, date, ReservaCancha.EstadoReserva.CANCELADA).stream()
                .filter(reservation -> ignoredId == null || !ignoredId.equals(reservation.getIdReserva()))
                .anyMatch(reservation -> start.isBefore(reservation.getHoraFin()) && end.isAfter(reservation.getHoraInicio()));
        if (conflict) throw new IllegalStateException("Ese horario ya está ocupado.");
    }
}
