package com.example.apifutbol.service;

import com.example.apifutbol.entity.*;
import com.example.apifutbol.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

@Service
public class PartidoReservationWorkflowService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final PartidoRepository partidos;
    private final ReservaCanchaRepository reservas;
    private final CanchaRepository canchas;
    private final TurnoCanchaRepository turnos;
    private final UsuarioRepository usuarios;
    private final NotificacionRepository notificaciones;
    private final com.example.apifutbol.service.ReservationEmailService emails;
    private final EquipoRepository equipos;

    public record CreateRequest(Long idCancha, String nombrePartido, LocalDate fechaPartido, LocalTime horaPartido,
                                Integer duracionHoras, String formato, BigDecimal costoPorJugador,
                                String tipoAcceso, String codigoAcceso, Long idEquipoLocal,
                                String modalidadApuesta, BigDecimal montoApuesta, String notaApuesta) {}
    public record AvailabilityRequest(Long idCancha, LocalDate fecha, LocalTime horaInicio, Integer duracionHoras, String formato) {}
    public record TimeOption(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, BigDecimal tarifaHora) {}
    public record AvailabilityResponse(boolean disponible, String mensaje, LocalTime horaFin,
                                       BigDecimal tarifaHora, BigDecimal costoCanchaTotal,
                                       List<TimeOption> alternativas, Long idCanchaAlternativa,
                                       String nombreCanchaAlternativa) {}
    public record VenueDecision(String decision, String motivo) {}
    public record RescheduleRequest(LocalDate fecha, LocalTime horaInicio) {}

    public PartidoReservationWorkflowService(PartidoRepository partidos, ReservaCanchaRepository reservas,
                                             CanchaRepository canchas, TurnoCanchaRepository turnos, UsuarioRepository usuarios,
                                             NotificacionRepository notificaciones, com.example.apifutbol.service.ReservationEmailService emails,
                                             EquipoRepository equipos) {
        this.partidos = partidos; this.reservas = reservas; this.canchas = canchas; this.turnos = turnos;
        this.usuarios = usuarios; this.notificaciones = notificaciones; this.emails = emails; this.equipos = equipos;
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(AvailabilityRequest request) {
        validateRequest(request.idCancha(), request.fecha(), request.horaInicio(), request.duracionHoras(), request.formato(), BigDecimal.ZERO, "PUBLICO", null);
        Cancha court = canchas.findById(request.idCancha()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la cancha."));
        LocalTime end = request.horaInicio().plusHours(request.duracionHoras());
        Rate rate = rateFor(court, request.fecha(), request.horaInicio(), end, request.formato());
        String reason = availabilityReason(court, request.fecha(), request.horaInicio(), end, request.formato());
        List<TimeOption> alternatives = reason == null ? List.of() : alternatives(court, request.fecha(), request.horaInicio(), request.duracionHoras(), request.formato(), 4);
        Cancha alternativeCourt = reason == null ? null : availableSiblingCourt(court, request.fecha(), request.horaInicio(), end, request.formato());
        return new AvailabilityResponse(reason == null, reason == null ? "Horario disponible." : reason, end,
                rate == null ? BigDecimal.ZERO : rate.amount(), rate == null ? BigDecimal.ZERO : rate.amount().multiply(BigDecimal.valueOf(request.duracionHoras())), alternatives,
                alternativeCourt == null ? null : alternativeCourt.getIdCancha(), alternativeCourt == null ? null : alternativeCourt.getNombreCancha());
    }

    @Transactional
    public Partido create(Long creatorId, CreateRequest request) {
        validateRequest(request.idCancha(), request.fechaPartido(), request.horaPartido(), request.duracionHoras(), request.formato(), request.costoPorJugador(), request.tipoAcceso(), request.codigoAcceso());
        Usuario creator = usuarios.findById(creatorId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión de usuario no válida."));
        Equipo localTeam = null;
        if (request.idEquipoLocal() != null) {
            localTeam = equipos.findDetailedById(request.idEquipoLocal()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos tu equipo."));
            if (localTeam.getCapitan() == null || !creatorId.equals(localTeam.getCapitan().getIdUsuario()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes organizar partidos con un equipo que capitaneas.");
        }
        if ("PUBLICO".equalsIgnoreCase(request.tipoAcceso()) && localTeam == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Selecciona un equipo que capitaneas para publicar el partido y recibir retos.");
        }

        Partido.ModalidadApuesta modalidad = Partido.ModalidadApuesta.SOLO_CANCHA;
        if (request.modalidadApuesta() != null && !request.modalidadApuesta().isBlank()) {
            try {
                modalidad = Partido.ModalidadApuesta.valueOf(request.modalidadApuesta().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Modalidad de apuesta no válida.");
            }
        }
        BigDecimal montoApuesta = request.montoApuesta();
        if (montoApuesta != null && montoApuesta.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto de la apuesta no puede ser negativo.");
        }
        String notaApuesta = request.notaApuesta() == null || request.notaApuesta().isBlank()
                ? null : request.notaApuesta().trim().substring(0, Math.min(request.notaApuesta().trim().length(), 250));

        Cancha court = canchas.findByIdForUpdate(request.idCancha()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la cancha."));
        LocalTime end = request.horaPartido().plusHours(request.duracionHoras());
        String reason = availabilityReason(court, request.fechaPartido(), request.horaPartido(), end, request.formato());
        if (reason != null) throw new ResponseStatusException(HttpStatus.CONFLICT, reason + alternativesText(court, request.fechaPartido(), request.horaPartido(), request.duracionHoras(), request.formato()));
        Rate rate = rateFor(court, request.fechaPartido(), request.horaPartido(), end, request.formato());
        if (rate == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "No se encontró una tarifa para el horario elegido.");
        BigDecimal total = rate.amount().multiply(BigDecimal.valueOf(request.duracionHoras())).setScale(2, RoundingMode.HALF_UP);
        ReservaCancha reservation = ReservaCancha.builder().cancha(court).usuarioReserva(creator)
                .nombreContacto((creator.getNombres() + " " + creator.getApellidos()).trim())
                .emailContacto(creator.getEmail()).telefonoContacto(creator.getTelefono())
                .fechaReserva(request.fechaPartido()).horaInicio(request.horaPartido()).horaFin(end)
                .montoTotal(total).montoAdelanto(BigDecimal.ZERO).metodoPago(ReservaCancha.MetodoPago.EFECTIVO)
                .estadoReserva(ReservaCancha.EstadoReserva.PENDIENTE_APROBACION).fechaCreacion(LocalDateTime.now(LIMA)).build();
        reservation = reservas.save(reservation);

        String privatePin = null;
        if (request.tipoAcceso().equalsIgnoreCase("PRIVADO")) {
            String requested = request.codigoAcceso() == null ? "" : request.codigoAcceso().trim();
            privatePin = (requested.matches("\\d{6}") && !partidos.existsByCodigoAcceso(requested))
                    ? requested : uniquePrivateCode();
        }

        Partido party = Partido.builder().creador(creator).equipoLocal(localTeam).reserva(reservation)
                .tipoPartido(modalidad == Partido.ModalidadApuesta.SOLO_CANCHA ? Partido.TipoPartido.AMISTOSO : Partido.TipoPartido.RETO_APUESTA)
                .modalidadApuesta(modalidad)
                .montoApuesta(montoApuesta)
                .notaApuesta(notaApuesta)
                .fechaPartido(request.fechaPartido()).horaPartido(request.horaPartido())
                .nombrePartido(request.nombrePartido() == null || request.nombrePartido().isBlank() ? null : request.nombrePartido().trim())
                .formato(request.formato()).duracionHoras(request.duracionHoras()).costoPorJugador(request.costoPorJugador())
                .tipoAcceso(Partido.TipoAcceso.valueOf(request.tipoAcceso().toUpperCase(Locale.ROOT)))
                .codigoAcceso(privatePin)
                .estadoPartido(Partido.EstadoPartido.PENDIENTE_APROBACION).fechaCreacion(LocalDateTime.now(LIMA)).build();
        party = partidos.save(party);
        notifyUser(court.getLocal().getPropietario(), "Nueva solicitud de partido", party.getNombrePartido() == null ? "Un jugador solicita reservar " + court.getNombreCancha() : party.getNombrePartido() + " solicita " + court.getNombreCancha(), "partidos/solicitudes-sede");
        emails.sendStatus(reservation, "Tu solicitud de partido fue enviada al dueño de la sede. Se habilitará cuando confirme la cancha y el horario.");
        return party;
    }

    @Transactional(readOnly = true)
    public Page<Partido> ownerPending(Long ownerId, Pageable pageable) {
        return partidos.findOwnerPending(ownerId, Partido.EstadoPartido.PENDIENTE_APROBACION, pageable);
    }

    @Transactional
    public Partido decide(Long ownerId, Long partyId, VenueDecision decision) {
        Partido party = partidos.findById(partyId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        if (party.getReserva() == null || party.getReserva().getCancha().getLocal().getPropietario() == null
                || !ownerId.equals(party.getReserva().getCancha().getLocal().getPropietario().getIdUsuario()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No administras esta reserva.");
        ReservaCancha reservation = party.getReserva();
        if (decision == null || decision.decision() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica ACEPTAR o RECHAZAR.");
        boolean accepting = decision.decision().equalsIgnoreCase("ACEPTAR");
        boolean rejecting = decision.decision().equalsIgnoreCase("RECHAZAR");
        if (!accepting && !rejecting) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decisión no válida.");
        if (accepting && party.getEstadoPartido() == Partido.EstadoPartido.BUSCANDO_RIVAL
                && reservation.getEstadoReserva() == ReservaCancha.EstadoReserva.CONFIRMADA) return party;
        if (rejecting && party.getEstadoPartido() == Partido.EstadoPartido.REPROGRAMACION_REQUERIDA
                && reservation.getEstadoReserva() == ReservaCancha.EstadoReserva.CANCELADA) return party;
        if (party.getEstadoPartido() != Partido.EstadoPartido.PENDIENTE_APROBACION)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud ya fue resuelta como " + party.getEstadoPartido() + ".");
        if (accepting) {
            reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CONFIRMADA);
            party.setEstadoPartido(Partido.EstadoPartido.BUSCANDO_RIVAL);
            String msg = party.getTipoAcceso() == Partido.TipoAcceso.PRIVADO
                    ? "La sede confirmó la reserva. Comparte tu código PIN con tu amigo para hacer match."
                    : "La sede confirmó la reserva; el partido ya está publicado.";
            party.setMensajeEstado(msg);
            notifyUser(party.getCreador(), "Tu partido fue aceptado", msg, "match_detail/" + party.getIdPartido());
            emails.sendStatus(reservation, msg);
        } else {
            reservation.setEstadoReserva(ReservaCancha.EstadoReserva.CANCELADA);
            party.setEstadoPartido(Partido.EstadoPartido.REPROGRAMACION_REQUERIDA);
            String options = alternativesText(reservation.getCancha(), reservation.getFechaReserva(), reservation.getHoraInicio(), party.getDuracionHoras(), party.getFormato(), 4);
            party.setMensajeEstado((decision.motivo() == null ? "La sede informó que ya no puede aceptar ese horario." : decision.motivo()) + options);
            notifyUser(party.getCreador(), "Horario no disponible", party.getMensajeEstado() + " Puedes aceptar una alternativa o cambiar la cancha y el horario.", "match_detail/" + party.getIdPartido());
            emails.sendStatus(reservation, party.getMensajeEstado());
        }
        return partidos.save(party);
    }

    @Transactional
    public Partido reschedule(Long creatorId, Long partyId, RescheduleRequest request) {
        Partido party = partidos.findById(partyId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        if (!party.getCreador().getIdUsuario().equals(creatorId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes modificar este partido.");
        if (party.getEstadoPartido() != Partido.EstadoPartido.REPROGRAMACION_REQUERIDA) throw new ResponseStatusException(HttpStatus.CONFLICT, "El partido no está esperando una reprogramación.");
        Cancha court = canchas.findByIdForUpdate(party.getReserva().getCancha().getIdCancha()).orElseThrow();
        LocalTime end = request.horaInicio().plusHours(party.getDuracionHoras());
        String reason = availabilityReason(court, request.fecha(), request.horaInicio(), end, party.getFormato());
        if (reason != null) throw new ResponseStatusException(HttpStatus.CONFLICT, reason + alternativesText(court, request.fecha(), request.horaInicio(), party.getDuracionHoras(), party.getFormato()));
        Rate rate = rateFor(court, request.fecha(), request.horaInicio(), end, party.getFormato());
        ReservaCancha old = party.getReserva(); old.setEstadoReserva(ReservaCancha.EstadoReserva.CANCELADA);
        BigDecimal total = rate.amount().multiply(BigDecimal.valueOf(party.getDuracionHoras())).setScale(2, RoundingMode.HALF_UP);
        ReservaCancha next = reservas.save(ReservaCancha.builder().cancha(court).usuarioReserva(party.getCreador())
                .nombreContacto(old.getNombreContacto()).emailContacto(old.getEmailContacto()).telefonoContacto(old.getTelefonoContacto())
                .fechaReserva(request.fecha()).horaInicio(request.horaInicio()).horaFin(end).montoTotal(total)
                .montoAdelanto(BigDecimal.ZERO).metodoPago(old.getMetodoPago()).estadoReserva(ReservaCancha.EstadoReserva.PENDIENTE_APROBACION)
                .fechaCreacion(LocalDateTime.now(LIMA)).build());
        party.setReserva(next); party.setFechaPartido(request.fecha()); party.setHoraPartido(request.horaInicio());
        party.setEstadoPartido(Partido.EstadoPartido.PENDIENTE_APROBACION); party.setMensajeEstado("Se solicitó a la sede el nuevo horario.");
        notifyUser(court.getLocal().getPropietario(), "Nueva propuesta de horario", "El capitán propone " + request.fecha() + " " + request.horaInicio() + " para " + court.getNombreCancha() + ".", "partidos/solicitudes-sede");
        return partidos.save(party);
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse availability(Long courtId, LocalDate date, LocalTime start, Integer hours, String format) {
        return availability(new AvailabilityRequest(courtId, date, start, hours, format));
    }

    private Cancha availableSiblingCourt(Cancha selected, LocalDate date, LocalTime start, LocalTime end, String format) {
        if (selected.getLocal() == null || selected.getLocal().getIdLocal() == null) return null;
        boolean f11 = format != null && format.toUpperCase(Locale.ROOT).contains("11");
        return canchas.findByLocal_IdLocalOrderByIdCanchaAsc(selected.getLocal().getIdLocal()).stream()
                .filter(candidate -> !candidate.getIdCancha().equals(selected.getIdCancha()))
                .filter(candidate -> candidate.getEstado() == null || candidate.getEstado().name().equals("ACTIVA")
                        || candidate.getEstado().name().equals("DISPONIBLE"))
                .filter(candidate -> supportsFormat(candidate, f11))
                .filter(candidate -> availabilityReason(candidate, date, start, end, format) == null)
                .findFirst().orElse(null);
    }

    private boolean supportsFormat(Cancha court, boolean f11) {
        String modality = court.getModalidad() == null ? "" : court.getModalidad().name();
        if (f11) return modality.contains("11") || (court.getLocal() != null && Boolean.TRUE.equals(court.getLocal().getFutbol11Habilitado()));
        return modality.contains("7") || modality.contains("11");
    }

    private void validateRequest(Long courtId, LocalDate date, LocalTime start, Integer hours, String format, BigDecimal cost, String access, String code) {
        if (courtId == null || date == null || start == null || hours == null || hours < 1 || hours > 5
                || format == null || !(format.equalsIgnoreCase("FUTBOL_7") || format.equalsIgnoreCase("FUTBOL_11") || format.equalsIgnoreCase("Fútbol 7") || format.equalsIgnoreCase("Fútbol 11"))
                || cost == null || cost.signum() < 0 || access == null || !(access.equalsIgnoreCase("PUBLICO") || access.equalsIgnoreCase("PRIVADO"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa cancha, fecha, hora, duración, formato, costo y acceso válidos.");
        }
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now(LIMA))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El día y la hora deben ser futuros.");
        if (access.equalsIgnoreCase("PRIVADO") && code != null && !code.isBlank() && !code.matches("\\d{6}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El PIN privado debe tener 6 dígitos.");
    }

    private String availabilityReason(Cancha court, LocalDate date, LocalTime start, LocalTime end, String format) {
        if (date == null || start == null || end == null || !end.isAfter(start)) return "La fecha o duración no es válida.";
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now(LIMA))) return "La fecha y la hora deben ser futuras.";
        boolean f11 = format != null && format.toUpperCase(Locale.ROOT).contains("11");
        String modality = court.getModalidad() == null ? "" : court.getModalidad().name();
        if (f11 && !modality.contains("11") && (court.getLocal() == null || !Boolean.TRUE.equals(court.getLocal().getFutbol11Habilitado()))) return "Esta cancha no está habilitada para Fútbol 11.";
        if (!f11 && !modality.contains("7") && !modality.contains("11")) return "Esta cancha no está habilitada para Fútbol 7.";
        int day = date.getDayOfWeek().getValue();
        boolean shiftCovers = turnos.findByCancha_IdCanchaAndDiaSemanaAndDisponibleTrue(court.getIdCancha(), (byte) day).stream()
                .anyMatch(t -> !start.isBefore(t.getHoraInicio()) && !end.isAfter(t.getHoraFin()));
        if (!shiftCovers) return "La sede no registró un turno que cubra ese día, hora y duración.";
        boolean occupied = reservas.findByCancha_IdCanchaAndFechaReservaAndEstadoReservaNot(court.getIdCancha(), date, ReservaCancha.EstadoReserva.CANCELADA).stream()
                .anyMatch(r -> start.isBefore(r.getHoraFin()) && end.isAfter(r.getHoraInicio()));
        return occupied ? "Ese horario ya está ocupado por otra reserva." : null;
    }

    private record Rate(BigDecimal amount) {}
    private Rate rateFor(Cancha court, LocalDate date, LocalTime start, LocalTime end, String format) {
        Byte day = (byte) date.getDayOfWeek().getValue();
        LocalDeportivo venue = court.getLocal();
        boolean night = start.getHour() >= 18;
        boolean f11 = format != null && format.toUpperCase(Locale.ROOT).contains("11");
        BigDecimal formatRate = f11
                ? (night ? venue.getPrecioNocturnoF11() : venue.getPrecioDiurnoF11())
                : null;
        if (formatRate != null && formatRate.signum() > 0) return new Rate(formatRate);
        BigDecimal shiftRate = turnos.findByCancha_IdCanchaAndDiaSemanaAndDisponibleTrue(court.getIdCancha(), day).stream()
                .filter(t -> !start.isBefore(t.getHoraInicio()) && !end.isAfter(t.getHoraFin()))
                .map(TurnoCancha::getPrecioHoraTurno).filter(Objects::nonNull).filter(value -> value.signum() > 0).findFirst().orElse(null);
        if (shiftRate != null) return new Rate(shiftRate);
        BigDecimal venueRate = f11
                ? (night ? venue.getPrecioNocturnoF11() : venue.getPrecioDiurnoF11())
                : (night ? venue.getPrecioNocturno() : venue.getPrecioDiurno());
        return new Rate(venueRate != null && venueRate.signum() > 0 ? venueRate : court.getPrecioBaseHora());
    }

    private List<TimeOption> alternatives(Cancha court, LocalDate date, LocalTime requested, int hours, String format, int limit) {
        List<TimeOption> result = new ArrayList<>();
        for (int offset = 30; offset <= 120 && result.size() < limit; offset += 30) {
            LocalTime candidate = requested.plusMinutes(offset);
            if (availabilityReason(court, date, candidate, candidate.plusHours(hours), format) != null) continue;
            Rate rate = rateFor(court, date, candidate, candidate.plusHours(hours), format);
            result.add(new TimeOption(date, candidate, candidate.plusHours(hours), rate.amount()));
        }
        return result;
    }

    private String alternativesText(Cancha court, LocalDate date, LocalTime requested, int hours, String format) {
        return alternativesText(court, date, requested, hours, format, 4);
    }
    private String alternativesText(Cancha court, LocalDate date, LocalTime requested, int hours, String format, int count) {
        List<TimeOption> options = alternatives(court, date, requested, hours, format, count);
        if (options.isEmpty()) return " No encontramos otro horario cercano; prueba otra fecha o cancha.";
        return " Horarios cercanos disponibles: " + options.stream().map(o -> o.horaInicio().toString()).reduce((a,b) -> a + ", " + b).orElse("") + ".";
    }

    private String uniquePrivateCode() {
        java.security.SecureRandom random = new java.security.SecureRandom();
        String code;
        do { code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000)); }
        while (partidos.existsByCodigoAcceso(code));
        return code;
    }

    private void notifyUser(Usuario user, String title, String body, String route) {
        notificaciones.save(Notificacion.builder().usuarioDestino(user).titulo(title).cuerpo(body)
                .tipoNotificacion(Notificacion.TipoNotificacion.RESERVA_CONFIRMADA).rutaNavegacion(route).leido(false).fechaCreacion(LocalDateTime.now(LIMA)).build());
    }
}
