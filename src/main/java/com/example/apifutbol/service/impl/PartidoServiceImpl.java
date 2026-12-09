package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.PartidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartidoServiceImpl implements PartidoService {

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
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Partido> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Partido> findPublished(Pageable pageable) {
        var lima = java.time.ZoneId.of("America/Lima");
        return repository.findPublishedUpcoming(Partido.TipoAcceso.PUBLICO, java.time.LocalDate.now(lima), java.time.LocalTime.now(lima), java.util.List.of(
                Partido.EstadoPartido.BUSCANDO_RIVAL,
                Partido.EstadoPartido.PROGRAMADO),
                com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Partido> findVisibleUpcoming(Long creatorId, Pageable pageable) {
        var lima = java.time.ZoneId.of("America/Lima");
        return repository.findVisibleUpcoming(Partido.TipoAcceso.PUBLICO, Partido.TipoAcceso.PRIVADO, creatorId,
                java.time.LocalDate.now(lima), java.time.LocalTime.now(lima),
                java.util.List.of(Partido.EstadoPartido.BUSCANDO_RIVAL, Partido.EstadoPartido.PROGRAMADO),
                java.util.List.of(Partido.EstadoPartido.PENDIENTE_APROBACION,
                        Partido.EstadoPartido.REPROGRAMACION_REQUERIDA,
                        Partido.EstadoPartido.BUSCANDO_RIVAL, Partido.EstadoPartido.PROGRAMADO),
                com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA,
                java.util.List.of(com.example.apifutbol.entity.ReservaCancha.EstadoReserva.PENDIENTE_APROBACION,
                        com.example.apifutbol.entity.ReservaCancha.EstadoReserva.CONFIRMADA), pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Partido findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Partido no encontrado."));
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
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Indica el equipo que lanza el reto.");
        }
        var local = equipoRepository.findById(request.getEquipoLocal().getIdEquipo())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Equipo retador no encontrado."));
        if (local.getCapitan() == null || !captainId.equals(local.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Solo el capitán puede lanzar retos en nombre de su equipo.");
        }
        if (request.getEquipoVisitante() != null && request.getEquipoVisitante().getIdEquipo() != null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "El equipo rival debe aceptar primero el reto; no se puede asignar directamente.");
        }
        request.setCreador(usuarioRepository.findById(captainId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED, "Usuario no encontrado.")));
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
            throw new org.springframework.security.access.AccessDeniedException("Solo quien organiza el partido puede editarlo.");
        }
        Long currentHomeId = existente.getEquipoLocal() == null ? null : existente.getEquipoLocal().getIdEquipo();
        if (obj.getEquipoLocal() == null || obj.getEquipoLocal().getIdEquipo() == null
                || currentHomeId == null || !currentHomeId.equals(obj.getEquipoLocal().getIdEquipo())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "No se puede cambiar el equipo que organiza el partido.");
        }
        Long currentAwayId = existente.getEquipoVisitante() == null ? null : existente.getEquipoVisitante().getIdEquipo();
        Long requestedAwayId = obj.getEquipoVisitante() == null ? null : obj.getEquipoVisitante().getIdEquipo();
        if (currentAwayId == null && requestedAwayId != null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "El equipo rival solo se asigna al aceptar un reto.");
        }
        if (currentAwayId != null && requestedAwayId != null && !currentAwayId.equals(requestedAwayId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "No puedes reemplazar un rival aceptado desde edición.");
        }
        if (obj.getEquipoLocal() == null || obj.getEquipoLocal().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipoLocal.");
        }
        if (obj.getEquipoLocal() != null) {
            obj.setEquipoLocal(equipoRepository.findById(obj.getEquipoLocal().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipoLocal con el ID indicado.")));
        }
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
        // Preserve the owner; editing the match must not transfer its organizer.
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
}
