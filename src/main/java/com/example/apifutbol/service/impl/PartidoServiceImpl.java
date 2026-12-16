package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.entity.TablaPosicionTorneo;
import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.TablaPosicionTorneoRepository;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.PartidoService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.apifutbol.entity.DesignacionArbitro;
import com.example.apifutbol.repository.DesignacionArbitroRepository;


@Service
public class PartidoServiceImpl implements PartidoService {

    private static final Set<Partido.EstadoPartido> ALLOWED_LIVE_STATES = Set.of(
            Partido.EstadoPartido.PROGRAMADO,
            Partido.EstadoPartido.EN_VIVO_1T,
            Partido.EstadoPartido.ENTRETIEMPO,
            Partido.EstadoPartido.EN_VIVO_2T,
            Partido.EstadoPartido.FINALIZADO,
            Partido.EstadoPartido.SUSPENDIDO
    );

    @Autowired
    private PartidoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Autowired
    private ReservaCanchaRepository reservaCanchaRepository;

    @Autowired
    private TorneoRepository torneoRepository;

    @Autowired
    private TablaPosicionTorneoRepository tablaPosicionTorneoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DesignacionArbitroRepository designacionArbitroRepository;

    @Autowired
    private TournamentLifecycleService tournamentLifecycleService;

    @Autowired
    private com.example.apifutbol.repository.NotificacionRepository notificacionRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional
    public Page<Partido> findPublished(Pageable pageable) {
        var lima = java.time.ZoneId.of("America/Lima");
        return repository.findPublishedUpcoming(
                java.time.LocalDate.now(lima),
                java.time.LocalTime.now(lima),
                java.util.List.of(Partido.EstadoPartido.BUSCANDO_RIVAL, Partido.EstadoPartido.PROGRAMADO),
                com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA,
                pageable);
    }

    @Transactional
    public Page<Partido> findVisibleUpcoming(Long creatorId, Pageable pageable) {
        var lima = java.time.ZoneId.of("America/Lima");
        return repository.findVisibleUpcoming(
                creatorId,
                java.time.LocalDate.now(lima),
                java.time.LocalTime.now(lima),
                java.util.List.of(Partido.EstadoPartido.BUSCANDO_RIVAL, Partido.EstadoPartido.PROGRAMADO),
                java.util.List.of(Partido.EstadoPartido.PENDIENTE_APROBACION,
                        Partido.EstadoPartido.REPROGRAMACION_REQUERIDA,
                        Partido.EstadoPartido.BUSCANDO_RIVAL, Partido.EstadoPartido.PROGRAMADO),
                com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA,
                java.util.List.of(com.example.apifutbol.entity.ReservaCancha.EstadoReserva.PENDIENTE_APROBACION,
                        com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA),
                pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Partido findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Partido no encontrado."));
    }

    @Transactional
    public Partido actualizarEstadoEnVivo(
            Long id,
            Long actorId,
            String estadoPartido,
            Integer golesLocal,
            Integer golesVisitante,
            Long idJugadorMvp) {
        Partido partido = this.findById(id);
        Partido.EstadoPartido estadoAnterior = partido.getEstadoPartido();

        boolean isReferee = partido.getArbitro() != null
                && actorId.equals(partido.getArbitro().getIdArbitro());
        boolean isCreator = partido.getCreador() != null
                && actorId.equals(partido.getCreador().getIdUsuario());
        boolean isHomeCaptain = partido.getEquipoLocal() != null
                && partido.getEquipoLocal().getCapitan() != null
                && actorId.equals(partido.getEquipoLocal().getCapitan().getIdUsuario());
        boolean isVenueOwner = partido.getReserva() != null
                && partido.getReserva().getCancha() != null
                && partido.getReserva().getCancha().getLocal() != null
                && partido.getReserva().getCancha().getLocal().getPropietario() != null
                && actorId.equals(partido.getReserva().getCancha().getLocal().getPropietario().getIdUsuario());
        boolean isTournamentVenueOwner = partido.getTorneo() != null
                && partido.getTorneo().getLocal() != null
                && partido.getTorneo().getLocal().getPropietario() != null
                && actorId.equals(partido.getTorneo().getLocal().getPropietario().getIdUsuario());
        boolean isTournamentOrganizer = partido.getTorneo() != null
                && partido.getTorneo().getOrganizador() != null
                && actorId.equals(partido.getTorneo().getOrganizador().getIdUsuario());

        if (!isReferee && !isVenueOwner && !isCreator && !isHomeCaptain && !isTournamentVenueOwner && !isTournamentOrganizer) {
            throw new AccessDeniedException(
                    "Solo el árbitro designado, el dueño de la sede o el organizador pueden controlar el partido en vivo.");
        }

        if (estadoPartido != null && !estadoPartido.isBlank()) {
            Partido.EstadoPartido parsed;
            try {
                parsed = Partido.EstadoPartido.valueOf(estadoPartido.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de partido no válido: " + estadoPartido);
            }
            if (!ALLOWED_LIVE_STATES.contains(parsed)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede cambiar al estado: " + parsed);
            }
            partido.setEstadoPartido(parsed);
        }

        if (golesLocal != null) {
            if (golesLocal < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los goles locales no pueden ser negativos.");
            }
            partido.setGolesLocal(golesLocal);
        }
        if (golesVisitante != null) {
            if (golesVisitante < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los goles visitantes no pueden ser negativos.");
            }
            partido.setGolesVisitante(golesVisitante);
        }
        if (idJugadorMvp != null) {
            var mvp = usuarioRepository.findById(idJugadorMvp)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador MVP no encontrado."));
            partido.setJugadorMvp(mvp);
        }

        Partido saved = repository.save(partido);

        boolean recienFinalizado = estadoAnterior != Partido.EstadoPartido.FINALIZADO
                && saved.getEstadoPartido() == Partido.EstadoPartido.FINALIZADO;

        if (recienFinalizado && saved.getArbitro() != null) {
            var arbitro = saved.getArbitro();
            int actuales = arbitro.getPartidosArbitrados() == null ? 0 : arbitro.getPartidosArbitrados();
            arbitro.setPartidosArbitrados(actuales + 1);
            perfilArbitroRepository.save(arbitro);

            designacionArbitroRepository
                    .findByPartido_IdPartido(saved.getIdPartido(), Pageable.unpaged())
                    .getContent()
                    .stream()
                    .filter(d -> d.getEstadoAceptacion() == DesignacionArbitro.EstadoAceptacion.ACEPTADO)
                    .forEach(d -> {
                        d.setEstadoPagoHonorario(DesignacionArbitro.EstadoPagoHonorario.LIBERADO_PAGADO);
                        d.setFechaPago(java.time.LocalDateTime.now(java.time.ZoneId.of("America/Lima")));
                        designacionArbitroRepository.save(d);
                    });
        }

        // Si pertenece a un torneo y ya finalizó, recalcular la tabla de posiciones automáticamente
        if (saved.getTorneo() != null && saved.getEstadoPartido() == Partido.EstadoPartido.FINALIZADO) {
            recalcularTablaTorneo(saved.getTorneo());
            tournamentLifecycleService.procesarAvanceTrasFinalizacion(saved);
        }

        return saved;
    }

    private void recalcularTablaTorneo(Torneo torneo) {
        Long torneoId = torneo.getIdTorneo();
        List<Partido> partidos = repository.findByTorneo_IdTorneo(torneoId, Pageable.unpaged()).getContent();

        Map<Long, Equipo> equiposById = new LinkedHashMap<>();
        for (Partido p : partidos) {
            if (p.getEquipoLocal() != null) {
                equiposById.put(p.getEquipoLocal().getIdEquipo(), p.getEquipoLocal());
            }
            if (p.getEquipoVisitante() != null) {
                equiposById.put(p.getEquipoVisitante().getIdEquipo(), p.getEquipoVisitante());
            }
        }

        Map<Long, TablaPosicionTorneo> tablaByEquipo = new LinkedHashMap<>();
        List<TablaPosicionTorneo> existentes = tablaPosicionTorneoRepository
                .findByTorneo_IdTorneo(torneoId, Pageable.unpaged()).getContent();

        for (TablaPosicionTorneo row : existentes) {
            if (row.getEquipo() != null) {
                row.setPartidosJugados(0);
                row.setGanados(0);
                row.setEmpatados(0);
                row.setPerdidos(0);
                row.setGolesFavor(0);
                row.setGolesContra(0);
                row.setPuntos(0);
                tablaByEquipo.put(row.getEquipo().getIdEquipo(), row);
            }
        }

        for (Map.Entry<Long, Equipo> entry : equiposById.entrySet()) {
            tablaByEquipo.computeIfAbsent(entry.getKey(), teamId -> TablaPosicionTorneo.builder()
                    .id(new TablaPosicionTorneo.TablaPosicionTorneoId(torneoId, teamId))
                    .torneo(torneo)
                    .equipo(entry.getValue())
                    .partidosJugados(0)
                    .ganados(0)
                    .empatados(0)
                    .perdidos(0)
                    .golesFavor(0)
                    .golesContra(0)
                    .puntos(0)
                    .build());
        }

        for (Partido p : partidos) {
            if (p.getEstadoPartido() != Partido.EstadoPartido.FINALIZADO
                    || p.getEquipoLocal() == null
                    || p.getEquipoVisitante() == null) {
                continue;
            }
            TablaPosicionTorneo local = tablaByEquipo.get(p.getEquipoLocal().getIdEquipo());
            TablaPosicionTorneo visita = tablaByEquipo.get(p.getEquipoVisitante().getIdEquipo());
            if (local == null || visita == null) continue;

            int gl = p.getGolesLocal() == null ? 0 : p.getGolesLocal();
            int gv = p.getGolesVisitante() == null ? 0 : p.getGolesVisitante();

            local.setPartidosJugados(local.getPartidosJugados() + 1);
            local.setGolesFavor(local.getGolesFavor() + gl);
            local.setGolesContra(local.getGolesContra() + gv);

            visita.setPartidosJugados(visita.getPartidosJugados() + 1);
            visita.setGolesFavor(visita.getGolesFavor() + gv);
            visita.setGolesContra(visita.getGolesContra() + gl);

            if (gl > gv) {
                local.setGanados(local.getGanados() + 1);
                local.setPuntos(local.getPuntos() + 3);
                visita.setPerdidos(visita.getPerdidos() + 1);
            } else if (gv > gl) {
                visita.setGanados(visita.getGanados() + 1);
                visita.setPuntos(visita.getPuntos() + 3);
                local.setPerdidos(local.getPerdidos() + 1);
            } else {
                local.setEmpatados(local.getEmpatados() + 1);
                local.setPuntos(local.getPuntos() + 1);
                visita.setEmpatados(visita.getEmpatados() + 1);
                visita.setPuntos(visita.getPuntos() + 1);
            }
        }

        tablaPosicionTorneoRepository.saveAll(tablaByEquipo.values());
    }

    @Transactional
    @Override
    public Partido create(Partido obj) {
        if (obj.getCreador() == null || obj.getCreador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar creador.");
        }
        if (obj.getCreador() != null) {
            obj.setCreador(usuarioRepository.findById(obj.getCreador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe creador con el ID indicado.")));
        }
        if (obj.getEquipoLocal() == null || obj.getEquipoLocal().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipoLocal.");
        }
        if (obj.getEquipoLocal() != null) {
            obj.setEquipoLocal(equipoRepository.findById(obj.getEquipoLocal().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipoLocal con el ID indicado.")));
        }
        if (obj.getEquipoVisitante() != null) {
            obj.setEquipoVisitante(equipoRepository.findById(obj.getEquipoVisitante().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipoVisitante con el ID indicado.")));
        }
        if (obj.getReserva() != null) {
            obj.setReserva(reservaCanchaRepository.findById(obj.getReserva().getIdReserva())
                    .orElseThrow(() -> new IllegalArgumentException("No existe reserva con el ID indicado.")));
        }
        if (obj.getTorneo() != null) {
            obj.setTorneo(torneoRepository.findById(obj.getTorneo().getIdTorneo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe torneo con el ID indicado.")));
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        if (obj.getJugadorMvp() != null) {
            obj.setJugadorMvp(usuarioRepository.findById(obj.getJugadorMvp().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorMvp con el ID indicado.")));
        }
        obj.setIdPartido(null);
        obj.setFechaCreacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    public Partido createForCaptain(Long captainId, Partido request) {
        if (request.getEquipoLocal() == null || request.getEquipoLocal().getIdEquipo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el equipo que lanza el reto.");
        }
        var local = equipoRepository.findById(request.getEquipoLocal().getIdEquipo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo retador no encontrado."));
        if (local.getCapitan() == null || !captainId.equals(local.getCapitan().getIdUsuario())) {
            throw new AccessDeniedException("Solo el capitán puede lanzar retos en nombre de su equipo.");
        }
        if (request.getEquipoVisitante() != null && request.getEquipoVisitante().getIdEquipo() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El equipo rival debe aceptar primero el reto; no se puede asignar directamente.");
        }
        request.setCreador(usuarioRepository.findById(captainId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado.")));
        request.setEquipoLocal(local);
        return create(request);
    }

    @Transactional
    @Override
    public Partido update(Long id, Partido obj, Long actorId) {
        Partido existente = this.findById(id);
        boolean owner = existente.getCreador() != null && actorId.equals(existente.getCreador().getIdUsuario());
        boolean homeCaptain = existente.getEquipoLocal() != null && existente.getEquipoLocal().getCapitan() != null
                && actorId.equals(existente.getEquipoLocal().getCapitan().getIdUsuario());
        if (!owner && !homeCaptain) {
            throw new AccessDeniedException("Solo quien organiza el partido puede editarlo.");
        }
        Long currentHomeId = existente.getEquipoLocal() == null ? null : existente.getEquipoLocal().getIdEquipo();
        if (obj.getEquipoLocal() == null || obj.getEquipoLocal().getIdEquipo() == null
                || currentHomeId == null || !currentHomeId.equals(obj.getEquipoLocal().getIdEquipo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede cambiar el equipo que organiza el partido.");
        }
        Long currentAwayId = existente.getEquipoVisitante() == null ? null : existente.getEquipoVisitante().getIdEquipo();
        Long requestedAwayId = obj.getEquipoVisitante() == null ? null : obj.getEquipoVisitante().getIdEquipo();
        if (currentAwayId == null && requestedAwayId != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El equipo rival solo se asigna al aceptar un reto.");
        }
        if (currentAwayId != null && requestedAwayId != null && !currentAwayId.equals(requestedAwayId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes reemplazar un rival aceptado desde edición.");
        }
        if (obj.getEquipoLocal() == null || obj.getEquipoLocal().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipoLocal.");
        }
        obj.setEquipoLocal(equipoRepository.findById(obj.getEquipoLocal().getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException("No existe equipoLocal con el ID indicado.")));
        obj.setEquipoVisitante(existente.getEquipoVisitante());
        if (obj.getReserva() != null) {
            obj.setReserva(reservaCanchaRepository.findById(obj.getReserva().getIdReserva())
                    .orElseThrow(() -> new IllegalArgumentException("No existe reserva con el ID indicado.")));
        }
        if (obj.getTorneo() != null) {
            obj.setTorneo(torneoRepository.findById(obj.getTorneo().getIdTorneo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe torneo con el ID indicado.")));
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        if (obj.getJugadorMvp() != null) {
            obj.setJugadorMvp(usuarioRepository.findById(obj.getJugadorMvp().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorMvp con el ID indicado.")));
        }
        existente.setEquipoLocal(obj.getEquipoLocal());
        existente.setEquipoVisitante(obj.getEquipoVisitante());
        existente.setReserva(obj.getReserva());
        existente.setTorneo(obj.getTorneo());
        existente.setArbitro(obj.getArbitro());
        existente.setTipoPartido(obj.getTipoPartido());
        existente.setFechaPartido(obj.getFechaPartido());
        existente.setHoraPartido(obj.getHoraPartido());
        existente.setGolesLocal(obj.getGolesLocal());
        existente.setGolesVisitante(obj.getGolesVisitante());
        existente.setEstadoPartido(obj.getEstadoPartido());
        existente.setJugadorMvp(obj.getJugadorMvp());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Partido existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorCreador(Long idCreador, Pageable pageable) {
        return repository.findByCreador_IdUsuario(idCreador, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorEquipoLocal(Long idEquipoLocal, Pageable pageable) {
        return repository.findByEquipoLocal_IdEquipo(idEquipoLocal, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorEquipoVisitante(Long idEquipoVisitante, Pageable pageable) {
        return repository.findByEquipoVisitante_IdEquipo(idEquipoVisitante, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorReserva(Long idReserva, Pageable pageable) {
        return repository.findByReserva_IdReserva(idReserva, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorTorneo(Long idTorneo, Pageable pageable) {
        return repository.findByTorneo_IdTorneo(idTorneo, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorArbitro(Long idArbitro, Pageable pageable) {
        return repository.findByArbitro_IdArbitro(idArbitro, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> listarPorJugadorMvp(Long idJugadorMvp, Pageable pageable) {
        return repository.findByJugadorMvp_IdUsuario(idJugadorMvp, pageable);
    }

    @Transactional
    public void cancelarPartidosVencidosSinRival() {
        var lima = java.time.ZoneId.of("America/Lima");
        var ahora = java.time.LocalDateTime.now(lima);

        var pendientes = repository.findAll().stream()
                .filter(p -> p.getEstadoPartido() == Partido.EstadoPartido.BUSCANDO_RIVAL
                        && p.getEquipoVisitante() == null
                        && p.getFechaPartido() != null
                        && p.getHoraPartido() != null)
                .toList();

        for (Partido p : pendientes) {
            var inicio = java.time.LocalDateTime.of(p.getFechaPartido(), p.getHoraPartido());
            if (!inicio.isAfter(ahora)) {
                p.setEstadoPartido(Partido.EstadoPartido.CANCELADO);
                p.setMensajeEstado("Cancelado automáticamente por falta de rival.");
                repository.save(p);

                // Liberar la reserva de cancha al instante
                var reserva = p.getReserva();
                if (reserva != null && reserva.getEstadoReserva() != com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CANCELADA) {
                    reserva.setEstadoReserva(com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CANCELADA);
                    reservaCanchaRepository.save(reserva);

                    // Notificar al dueño de la sede que el horario quedó libre
                    var cancha = reserva.getCancha();
                    var propietario = (cancha != null && cancha.getLocal() != null) ? cancha.getLocal().getPropietario() : null;
                    if (propietario != null) {
                        notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                                .usuarioDestino(propietario)
                                .titulo("Horario liberado: sin rival")
                                .cuerpo("El partido \"" + (p.getNombrePartido() != null ? p.getNombrePartido() : "Partido #" + p.getIdPartido())
                                        + "\" fue cancelado por falta de rival. El horario de " + p.getHoraPartido().toString().substring(0, 5)
                                        + " en " + cancha.getNombreCancha() + " quedó libre.")
                                .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.SISTEMA)
                                .rutaNavegacion("court_management")
                                .leido(false)
                                .fechaCreacion(ahora)
                                .build());
                    }
                }

                // Notificar al organizador del partido
                if (p.getCreador() != null) {
                    notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                            .usuarioDestino(p.getCreador())
                            .titulo("Partido cancelado sin rival")
                            .cuerpo("Llegó la hora de inicio de \"" + (p.getNombrePartido() != null ? p.getNombrePartido() : "tu partido")
                                    + "\" sin rival confirmado. El partido se canceló y la cancha fue liberada.")
                            .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.SISTEMA)
                            .rutaNavegacion("match_detail/" + p.getIdPartido())
                            .leido(false)
                            .fechaCreacion(ahora)
                            .build());
                }
            }
        }
    }
}
