package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.TorneoRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class TournamentLifecycleService {
    private final TorneoRepository tournaments;
    private final InscripcionTorneoRepository registrations;

    public TournamentLifecycleService(TorneoRepository tournaments, InscripcionTorneoRepository registrations) {
        this.tournaments = tournaments;
        this.registrations = registrations;
    }

    @Scheduled(cron = "0 * * * * *", zone = "America/Lima")
    @Transactional
    public void closeExpiredRegistrations() {
        for (Torneo tournament : tournaments.findByEstadoAndFechaLimiteInscripcionLessThanEqual(
                Torneo.Estado.INSCRIPCIONES_ABIERTAS, LocalDateTime.now(ZoneId.of("America/Lima")))) {
            long registeredTeams = registrations.countByTorneo_IdTorneo(tournament.getIdTorneo());
            tournament.setEstado(registeredTeams < tournament.getMinEquipos()
                    ? Torneo.Estado.CANCELADO : Torneo.Estado.INSCRIPCIONES_CERRADAS);
        }
    }
}
