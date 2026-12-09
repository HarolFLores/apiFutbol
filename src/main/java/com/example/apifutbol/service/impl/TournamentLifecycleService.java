package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.TorneoRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class TournamentLifecycleService {
    private final TorneoRepository tournaments;
    private final InscripcionTorneoRepository registrations;
    private final ReservaCanchaRepository reservaCanchaRepository;

    public TournamentLifecycleService(
            TorneoRepository tournaments,
            InscripcionTorneoRepository registrations,
            ReservaCanchaRepository reservaCanchaRepository) {
        this.tournaments = tournaments;
        this.registrations = registrations;
        this.reservaCanchaRepository = reservaCanchaRepository;
    }

    @Scheduled(cron = "0 * * * * *", zone = "America/Lima")
    @Transactional
    public void closeExpiredRegistrations() {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("America/Lima"));
        List<Torneo> expired = tournaments.findByEstadoAndFechaLimiteInscripcionLessThanEqual(
                Torneo.Estado.INSCRIPCIONES_ABIERTAS, now);

        for (Torneo tournament : expired) {
            long approvedTeams = registrations.countByTorneo_IdTorneoAndEstadoInscripcionIn(
                    tournament.getIdTorneo(),
                    List.of(InscripcionTorneo.EstadoInscripcion.APROBADA));

            if (approvedTeams < tournament.getMinEquipos()) {
                var inscs = registrations.findByTorneo_IdTorneo(tournament.getIdTorneo(), Pageable.unpaged());
                registrations.deleteAll(inscs.getContent());
                tournaments.delete(tournament);
            } else {
                tournament.setEstado(Torneo.Estado.INSCRIPCIONES_CERRADAS);
                tournaments.save(tournament);
                reservarCanchaSiCorresponde(tournament);
            }
        }
    }

    public void reservarCanchaSiCorresponde(Torneo torneo) {
        if (torneo.getCanchas() == null || torneo.getCanchas().isEmpty() || torneo.getFechaInicio() == null) {
            return;
        }
        var cancha = torneo.getCanchas().iterator().next();
        var fecha = torneo.getFechaInicio().toLocalDate();
        var horaInicio = torneo.getFechaInicio().toLocalTime();
        var horaFin = (torneo.getFechaFin() != null && torneo.getFechaFin().toLocalTime().isAfter(horaInicio))
                ? torneo.getFechaFin().toLocalTime()
                : horaInicio.plusHours(2);

        if (reservaCanchaRepository.existsByCancha_IdCanchaAndFechaReservaAndHoraInicio(
                cancha.getIdCancha(), fecha, horaInicio)) {
            return;
        }

        ReservaCancha reserva = ReservaCancha.builder()
                .cancha(cancha)
                .usuarioReserva(torneo.getOrganizador())
                .nombreContacto("Torneo: " + torneo.getNombre())
                .emailContacto(torneo.getOrganizador() != null ? torneo.getOrganizador().getEmail() : null)
                .telefonoContacto(torneo.getOrganizador() != null ? torneo.getOrganizador().getTelefono() : null)
                .fechaReserva(fecha)
                .horaInicio(horaInicio)
                .horaFin(horaFin)
                .montoTotal(BigDecimal.ZERO)
                .montoAdelanto(BigDecimal.ZERO)
                .metodoPago(ReservaCancha.MetodoPago.EFECTIVO)
                .estadoReserva(ReservaCancha.EstadoReserva.CONFIRMADA)
                .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                .build();

        reservaCanchaRepository.save(reserva);
    }
}