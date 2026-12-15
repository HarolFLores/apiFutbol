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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class TournamentLifecycleService {
    private static final List<String> KNOCKOUT_ROUNDS = List.of(
            "Octavos de Final",
            "Cuartos de Final",
            "Semifinal",
            "Final"
    );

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

    /** Verifica si un partido pertenece a una llave eliminatoria (no puede terminar en empate). */
    public boolean esPartidoEliminatorio(Partido partido) {
        if (partido == null || partido.getTorneo() == null) return false;
        Torneo.Formato formato = partido.getTorneo().getFormato();
        if (formato == Torneo.Formato.ELIMINATORIA) return true;
        if (formato == Torneo.Formato.GRUPOS_Y_PLAYOFF) {
            String nombre = partido.getNombrePartido();
            return nombre != null && !nombre.startsWith("Grupo ");
        }
        return false;
    }

    /** Se ejecuta automáticamente cuando finaliza un partido de torneo. */
    @Transactional
    public void procesarAvanceTrasFinalizacion(Partido partidoFinalizado) {
        if (partidoFinalizado == null || partidoFinalizado.getTorneo() == null) return;
        Torneo torneo = tournaments.findById(partidoFinalizado.getTorneo().getIdTorneo()).orElse(null);
        if (torneo == null || torneo.getEstado() == Torneo.Estado.FINALIZADO) return;

        List<Partido> allMatches = new ArrayList<>(
                partidoRepository.findByTorneo_IdTorneo(torneo.getIdTorneo(), Pageable.unpaged()).getContent()
        );
        allMatches.sort(Comparator.comparing(Partido::getIdPartido));
        if (allMatches.isEmpty()) return;

        switch (torneo.getFormato()) {
            case LIGA -> {
                boolean allDone = allMatches.stream()
                        .allMatch(m -> m.getEstadoPartido() == Partido.EstadoPartido.FINALIZADO);
                if (allDone) {
                    torneo.setEstado(Torneo.Estado.FINALIZADO);
                    tournaments.save(torneo);
                }
            }
            case ELIMINATORIA -> avanzarFaseEliminatoria(torneo, allMatches);
            case GRUPOS_Y_PLAYOFF -> {
                boolean hasPlayoffs = allMatches.stream().anyMatch(m ->
                        m.getNombrePartido() != null && KNOCKOUT_ROUNDS.stream().anyMatch(m.getNombrePartido()::startsWith));
                if (!hasPlayoffs) {
                    List<Partido> groupMatches = allMatches.stream()
                            .filter(m -> m.getNombrePartido() != null && m.getNombrePartido().startsWith("Grupo "))
                            .toList();
                    boolean groupsDone = !groupMatches.isEmpty() && groupMatches.stream()
                            .allMatch(m -> m.getEstadoPartido() == Partido.EstadoPartido.FINALIZADO);
                    if (groupsDone) {
                        generarPlayoffsDesdeGrupos(torneo, groupMatches);
                    }
                } else {
                    avanzarFaseEliminatoria(torneo, allMatches);
                }
            }
        }
    }

    private void avanzarFaseEliminatoria(Torneo torneo, List<Partido> allMatches) {
        String currentRound = null;
        for (int i = KNOCKOUT_ROUNDS.size() - 1; i >= 0; i--) {
            String round = KNOCKOUT_ROUNDS.get(i);
            if (allMatches.stream().anyMatch(m -> m.getNombrePartido() != null && m.getNombrePartido().startsWith(round))) {
                currentRound = round;
                break;
            }
        }
        if (currentRound == null) return;

        final String activeRound = currentRound;
        List<Partido> roundMatches = allMatches.stream()
                .filter(m -> m.getNombrePartido() != null && m.getNombrePartido().startsWith(activeRound))
                .toList();

        boolean roundDone = !roundMatches.isEmpty() && roundMatches.stream()
                .allMatch(m -> m.getEstadoPartido() == Partido.EstadoPartido.FINALIZADO);
        if (!roundDone) return;

        List<Equipo> winners = new ArrayList<>();
        for (Partido m : roundMatches) {
            Equipo winner = resolveWinner(m);
            if (winner == null) return;
            winners.add(winner);
        }

        LocalDateTime now = LocalDateTime.now(ZoneId.of("America/Lima"));
        if ("Final".equals(activeRound) || winners.size() == 1) {
            torneo.setEstado(Torneo.Estado.FINALIZADO);
            tournaments.save(torneo);
            Equipo champion = winners.get(0);
            if (champion.getCapitan() != null) {
                notificacionRepository.save(Notificacion.builder()
                        .usuarioDestino(champion.getCapitan())
                        .titulo("🏆 ¡Campeón del torneo!")
                        .cuerpo(champion.getNombre() + " se coronó campeón de " + torneo.getNombre() + ".")
                        .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                        .rutaNavegacion("torneos/" + torneo.getIdTorneo())
                        .leido(false)
                        .fechaCreacion(now)
                        .build());
            }
            return;
        }

        String nextRound = switch (winners.size()) {
            case 2 -> "Final";
            case 4 -> "Semifinal";
            case 8 -> "Cuartos de Final";
            default -> "Siguiente Ronda";
        };

        // Evitar duplicados si la siguiente ronda ya fue creada
        boolean nextExists = allMatches.stream()
                .anyMatch(m -> m.getNombrePartido() != null && m.getNombrePartido().startsWith(nextRound));
        if (nextExists) return;

        LocalDateTime slot = nextSlotAfter(roundMatches, torneo);
        List<Partido> nextMatches = new ArrayList<>();
        for (int i = 0; i + 1 < winners.size(); i += 2) {
            String label = "Final".equals(nextRound) ? "Final" : nextRound + " · Llave " + ((i / 2) + 1);
            nextMatches.add(buildTournamentMatch(torneo, winners.get(i), winners.get(i + 1), label, slot));
            slot = slot.plusHours(1);
        }

        partidoRepository.saveAll(nextMatches);
        notifyAdvancingTeams(torneo, winners, nextRound, now);
    }

    private void generarPlayoffsDesdeGrupos(Torneo torneo, List<Partido> groupMatches) {
        List<InscripcionTorneo> approved = registrations
                .findByTorneo_IdTorneo(torneo.getIdTorneo(), Pageable.unpaged()).getContent().stream()
                .filter(i -> i.getEstadoInscripcion() == InscripcionTorneo.EstadoInscripcion.APROBADA
                        && i.getEquipo() != null
                        && i.getGrupo() != null && !i.getGrupo().isBlank())
                .toList();

        Map<String, List<Equipo>> teamsByGroup = new TreeMap<>();
        for (InscripcionTorneo insc : approved) {
            teamsByGroup.computeIfAbsent(insc.getGrupo().trim().toUpperCase(), k -> new ArrayList<>())
                    .add(insc.getEquipo());
        }
        if (teamsByGroup.size() < 2) return;

        Map<String, List<Equipo>> rankedByGroup = new TreeMap<>();
        for (Map.Entry<String, List<Equipo>> entry : teamsByGroup.entrySet()) {
            String group = entry.getKey();
            List<Equipo> groupTeams = entry.getValue();
            Map<Long, int[]> stats = new HashMap<>(); // [pts, dg, gf]
            for (Equipo e : groupTeams) {
                stats.put(e.getIdEquipo(), new int[]{0, 0, 0});
            }
            for (Partido m : groupMatches) {
                if (m.getEquipoLocal() == null || m.getEquipoVisitante() == null) continue;
                int[] loc = stats.get(m.getEquipoLocal().getIdEquipo());
                int[] vis = stats.get(m.getEquipoVisitante().getIdEquipo());
                if (loc == null || vis == null) continue;
                int gl = m.getGolesLocal() == null ? 0 : m.getGolesLocal();
                int gv = m.getGolesVisitante() == null ? 0 : m.getGolesVisitante();
                loc[1] += (gl - gv);
                loc[2] += gl;
                vis[1] += (gv - gl);
                vis[2] += gv;
                if (gl > gv) loc[0] += 3;
                else if (gv > gl) vis[0] += 3;
                else {
                    loc[0] += 1;
                    vis[0] += 1;
                }
            }
            List<Equipo> sorted = new ArrayList<>(groupTeams);
            sorted.sort((a, b) -> {
                int[] sa = stats.get(a.getIdEquipo());
                int[] sb = stats.get(b.getIdEquipo());
                if (sb[0] != sa[0]) return Integer.compare(sb[0], sa[0]);
                if (sb[1] != sa[1]) return Integer.compare(sb[1], sa[1]);
                if (sb[2] != sa[2]) return Integer.compare(sb[2], sa[2]);
                return Long.compare(a.getIdEquipo(), b.getIdEquipo());
            });
            if (sorted.size() >= 2) {
                rankedByGroup.put(group, sorted);
            }
        }

        LocalDateTime slot = nextSlotAfter(groupMatches, torneo);
        List<Partido> playoffMatches = new ArrayList<>();
        List<Equipo> qualified = new ArrayList<>();
        String roundName;

        if (rankedByGroup.size() == 2 && rankedByGroup.containsKey("A") && rankedByGroup.containsKey("B")) {
            roundName = "Semifinal";
            Equipo a1 = rankedByGroup.get("A").get(0), a2 = rankedByGroup.get("A").get(1);
            Equipo b1 = rankedByGroup.get("B").get(0), b2 = rankedByGroup.get("B").get(1);
            playoffMatches.add(buildTournamentMatch(torneo, a1, b2, "Semifinal · Llave 1", slot));
            playoffMatches.add(buildTournamentMatch(torneo, b1, a2, "Semifinal · Llave 2", slot.plusHours(1)));
            qualified.addAll(List.of(a1, a2, b1, b2));
        } else if (rankedByGroup.size() == 4
                && rankedByGroup.containsKey("A") && rankedByGroup.containsKey("B")
                && rankedByGroup.containsKey("C") && rankedByGroup.containsKey("D")) {
            roundName = "Cuartos de Final";
            Equipo a1 = rankedByGroup.get("A").get(0), a2 = rankedByGroup.get("A").get(1);
            Equipo b1 = rankedByGroup.get("B").get(0), b2 = rankedByGroup.get("B").get(1);
            Equipo c1 = rankedByGroup.get("C").get(0), c2 = rankedByGroup.get("C").get(1);
            Equipo d1 = rankedByGroup.get("D").get(0), d2 = rankedByGroup.get("D").get(1);
            playoffMatches.add(buildTournamentMatch(torneo, a1, b2, "Cuartos de Final · Llave 1", slot));
            playoffMatches.add(buildTournamentMatch(torneo, c1, d2, "Cuartos de Final · Llave 2", slot.plusHours(1)));
            playoffMatches.add(buildTournamentMatch(torneo, b1, a2, "Cuartos de Final · Llave 3", slot.plusHours(2)));
            playoffMatches.add(buildTournamentMatch(torneo, d1, c2, "Cuartos de Final · Llave 4", slot.plusHours(3)));
            qualified.addAll(List.of(a1, a2, b1, b2, c1, c2, d1, d2));
        } else {
            return;
        }

        partidoRepository.saveAll(playoffMatches);
        notifyAdvancingTeams(torneo, qualified, roundName, LocalDateTime.now(ZoneId.of("America/Lima")));
    }

    private Equipo resolveWinner(Partido m) {
        if (m.getEquipoLocal() == null || m.getEquipoVisitante() == null) return null;
        int gl = m.getGolesLocal() == null ? 0 : m.getGolesLocal();
        int gv = m.getGolesVisitante() == null ? 0 : m.getGolesVisitante();
        if (gl > gv) return m.getEquipoLocal();
        if (gv > gl) return m.getEquipoVisitante();
        return null;
    }

    private LocalDateTime nextSlotAfter(List<Partido> previousMatches, Torneo torneo) {
        LocalDateTime latest = previousMatches.stream()
                .filter(m -> m.getFechaPartido() != null && m.getHoraPartido() != null)
                .map(m -> LocalDateTime.of(m.getFechaPartido(), m.getHoraPartido()))
                .max(LocalDateTime::compareTo)
                .orElse(torneo.getFechaInicio() != null ? torneo.getFechaInicio() : LocalDateTime.now(ZoneId.of("America/Lima")));
        return latest.plusHours(1);
    }

    private void notifyAdvancingTeams(Torneo torneo, List<Equipo> teams, String roundName, LocalDateTime now) {
        for (Equipo team : teams) {
            if (team.getCapitan() != null) {
                notificacionRepository.save(Notificacion.builder()
                        .usuarioDestino(team.getCapitan())
                        .titulo("¡Avanzaste a " + roundName + "!")
                        .cuerpo(team.getNombre() + " ya tiene llave programada en " + roundName + " de " + torneo.getNombre() + ".")
                        .tipoNotificacion(Notificacion.TipoNotificacion.INSCRIPCION_TORNEO)
                        .rutaNavegacion("torneos/" + torneo.getIdTorneo())
                        .leido(false)
                        .fechaCreacion(now)
                        .build());
            }
        }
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
        int groupCount = n / 4;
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

    private List<Partido> generateRoundRobin(Torneo torneo, List<Equipo> inputTeams, String prefix, LocalDateTime startTime) {
        List<Equipo> teams = new ArrayList<>(inputTeams);
        if (teams.size() % 2 != 0) {
            teams.add(null);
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
