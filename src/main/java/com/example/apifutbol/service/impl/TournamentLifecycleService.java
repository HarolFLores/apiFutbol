package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.TorneoRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class TournamentLifecycleService {
    private final TorneoRepository tournaments;
    private final InscripcionTorneoRepository registrations;
    private final ReservaCanchaRepository reservaCanchaRepository;
    private final NotificacionRepository notificacionRepository;
    private final PartidoRepository partidoRepository;

    public TournamentLifecycleService(
            TorneoRepository tournaments,
            InscripcionTorneoRepository registrations,
            ReservaCanchaRepository reservaCanchaRepository,
            NotificacionRepository notificacionRepository,
            PartidoRepository partidoRepository) {
        this.tournaments = tournaments;
        this.registrations = registrations;
        this.reservaCanchaRepository = reservaCanchaRepository;
        this.notificacionRepository = notificacionRepository;
        this.partidoRepository = partidoRepository;
    }

    @Transactional
    public List<Partido> iniciarTorneo(Long tournamentId, Long ownerId) {
        Torneo torneo = tournaments.findById(tournamentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Torneo no encontrado."));

        boolean isVenueOwner = torneo.getLocal() != null
                && torneo.getLocal().getPropietario() != null
                && ownerId.equals(torneo.getLocal().getPropietario().getIdUsuario());
        if (!isVenueOwner) {
            throw new AccessDeniedException("Solo el dueño de la sede puede iniciar este torneo.");
        }
        if (torneo.getEstadoAprobacion() != Torneo.EstadoAprobacion.APROBADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El torneo aún no está aprobado.");
        }
        if (torneo.getEstado() == Torneo.Estado.EN_CURSO || torneo.getEstado() == Torneo.Estado.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este torneo ya fue iniciado o finalizado.");
        }
        if (partidoRepository.existsByTorneo_IdTorneo(tournamentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Los partidos de este torneo ya fueron generados.");
        }

        List<InscripcionTorneo> approved = new ArrayList<>(
                registrations.findByTorneo_IdTorneo(tournamentId, Pageable.unpaged()).getContent().stream()
                        .filter(i -> i.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.APROBADA)
                        .toList()
        );

        int count = approved.size();
        if (count < torneo.getMinEquipos()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Se necesitan al menos " + torneo.getMinEquipos() + " equipos aprobados para iniciar. Actualmente hay " + count + ".");
        }

        // Sorteo aleatorio
        Collections.shuffle(approved);

        List<Partido> generated = switch (torneo.getFormato()) {
            case ELIMINATORIA -> generateEliminatoria(torneo, approved);
            case LIGA -> generateLiga(torneo, approved);
            case GRUPOS_Y_PLAYOFF -> generateGrupos(torneo, approved);
        };

        List<Partido> savedMatches = partidoRepository.saveAll(generated);

        torneo.setEstado(Torneo.Estado.EN_CURSO);
        tournaments.save(torneo);
        reservarCanchaSiCorresponde(torneo);

        LocalDateTime now = LocalDateTime.now(ZoneId.of("America/Lima"));
        for (InscripcionTorneo insc : approved) {
            if (insc.getEquipo() != null && insc.getEquipo().getCapitan() != null) {
                notificacionRepository.save(Notificacion.builder()
                        .usuarioDestino(insc.getEquipo().getCapitan())
                        .titulo("¡El torneo ha comenzado!")
                        .cuerpo("Ya se realizó el sorteo de " + torneo.getNombre() + ". Revisa tus partidos programados.")
                        .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                        .rutaNavegacion("torneos/" + tournamentId)
                        .leido(false)
                        .fechaCreacion(now)
                        .build());
            }
        }
        return savedMatches;
    }

    private List<Partido> generateEliminatoria(Torneo torneo, List<InscripcionTorneo> approved) {
        int n = approved.size();
        if (!List.of(4, 8, 16).contains(n)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Eliminación directa requiere exactamente 4, 8 o 16 equipos aprobados (tienes " + n + ").");
        }
        String roundName = switch (n) {
            case 4 -> "Semifinal";
            case 8 -> "Cuartos de Final";
            default -> "Octavos de Final";
        };
        List<Partido> matches = new ArrayList<>();
        LocalDateTime slot = torneo.getFechaInicio();
        for (int i = 0; i < n; i += 2) {
            int llave = (i / 2) + 1;
            matches.add(buildTournamentMatch(
                    torneo,
                    approved.get(i).getEquipo(),
                    approved.get(i + 1).getEquipo(),
                    roundName + " · Llave " + llave,
                    slot
            ));
            slot = slot.plusHours(1);
        }
        return matches;
    }

    private List<Partido> generateLiga(Torneo torneo, List<InscripcionTorneo> approved) {
        List<Equipo> teams = new ArrayList<>(approved.stream().map(InscripcionTorneo::getEquipo).toList());
        if (teams.size() < 4) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El formato Liga requiere al menos 4 equipos aprobados.");
        }
        return generateRoundRobin(torneo, teams, null, torneo.getFechaInicio());
    }

    private List<Partido> generateGrupos(Torneo torneo, List<InscripcionTorneo> approved) {
        int n = approved.size();
        if (!List.of(8, 16).contains(n)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Grupos y Playoffs requiere exactamente 8 o 16 equipos aprobados (tienes " + n + ").");
        }
        int groupCount = n / 4; // 2 grupos (A, B) o 4 grupos (A, B, C, D)
        List<Partido> allMatches = new ArrayList<>();
        LocalDateTime slot = torneo.getFechaInicio();

        for (int g = 0; g < groupCount; g++) {
            String groupName = String.valueOf((char) ('A' + g));
            List<InscripcionTorneo> groupInscs = approved.subList(g * 4, (g + 1) * 4);
            List<Equipo> groupTeams = new ArrayList<>();
            for (InscripcionTorneo insc : groupInscs) {
                insc.setGrupo(groupName);
                registrations.save(insc);
                groupTeams.add(insc.getEquipo());
            }
            List<Partido> groupMatches = generateRoundRobin(torneo, groupTeams, "Grupo " + groupName, slot);
            allMatches.addAll(groupMatches);
            slot = slot.plusHours(groupMatches.size());
        }
        return allMatches;
    }

    /** Algoritmo Round-Robin (todos contra todos) */
    private List<Partido> generateRoundRobin(Torneo torneo, List<Equipo> inputTeams, String prefix, LocalDateTime startTime) {
        List<Equipo> teams = new ArrayList<>(inputTeams);
        if (teams.size() % 2 != 0) {
            teams.add(null); // Equipo fantasma para fecha libre
        }
        int n = teams.size();
        int totalRounds = n - 1;
        int half = n / 2;

        List<Partido> matches = new ArrayList<>();
        LocalDateTime slot = startTime;

        for (int round = 0; round < totalRounds; round++) {
            String label = (prefix != null ? prefix + " · " : "") + "Fecha " + (round + 1);
            for (int i = 0; i < half; i++) {
                Equipo home = teams.get(i);
                Equipo away = teams.get(n - 1 - i);
                if (home != null && away != null) {
                    matches.add(buildTournamentMatch(torneo, home, away, label, slot));
                    slot = slot.plusHours(1);
                }
            }
            // Rotar todos menos el primero
            Equipo last = teams.remove(n - 1);
            teams.add(1, last);
        }
        return matches;
    }

    private Partido buildTournamentMatch(Torneo torneo, Equipo local, Equipo visitante, String nombrePartido, LocalDateTime fechaHora) {
        return Partido.builder()
                .creador(torneo.getOrganizador())
                .torneo(torneo)
                .equipoLocal(local)
                .equipoVisitante(visitante)
                .nombrePartido(nombrePartido)
                .formato(torneo.getModalidad().name())
                .duracionHoras(1)
                .costoPorJugador(BigDecimal.ZERO)
                .tipoAcceso(Partido.TipoAcceso.PUBLICO)
                .tipoPartido(Partido.TipoPartido.TORNEO)
                .fechaPartido(fechaHora.toLocalDate())
                .horaPartido(fechaHora.toLocalTime())
                .golesLocal(0)
                .golesVisitante(0)
                .estadoPartido(Partido.EstadoPartido.PROGRAMADO)
                .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                .build();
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
                var inscs = registrations.findByTorneo_IdTorneo(tournament.getIdTorneo(), Pageable.unpaged()).getContent();

                for (InscripcionTorneo insc : inscs) {
                    if (insc.getEquipo() != null && insc.getEquipo().getCapitan() != null) {
                        notificacionRepository.save(Notificacion.builder()
                                .usuarioDestino(insc.getEquipo().getCapitan())
                                .titulo("Torneo cancelado por falta de equipos")
                                .cuerpo("El torneo " + tournament.getNombre()
                                        + " fue cancelado porque no alcanzó el mínimo de equipos al cierre de inscripciones.")
                                .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                                .rutaNavegacion("tournaments")
                                .leido(false)
                                .fechaCreacion(now)
                                .build());
                    }
                }

                registrations.deleteAll(inscs);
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
