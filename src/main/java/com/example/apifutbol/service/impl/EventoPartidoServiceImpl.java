package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.EventoPartido;
import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.EventoPartidoRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.EventoPartidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventoPartidoServiceImpl implements EventoPartidoService {

    @Autowired
    private EventoPartidoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<EventoPartido> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public EventoPartido findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("EventoPartido no encontrado."));
    }

    @Transactional
    @Override
    public EventoPartido create(EventoPartido obj) {
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        Partido partido = partidoRepository.findById(obj.getPartido().getIdPartido())
                .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado."));
        obj.setPartido(partido);

        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        var equipo = equipoRepository.findById(obj.getEquipo().getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado."));
        obj.setEquipo(equipo);

        if (obj.getJugadorPrincipal() == null || obj.getJugadorPrincipal().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar jugadorPrincipal.");
        }
        obj.setJugadorPrincipal(usuarioRepository.findById(obj.getJugadorPrincipal().getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("No existe jugadorPrincipal con el ID indicado.")));

        if (obj.getJugadorSecundario() != null && obj.getJugadorSecundario().getIdUsuario() != null) {
            obj.setJugadorSecundario(usuarioRepository.findById(obj.getJugadorSecundario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorSecundario con el ID indicado.")));
        } else {
            obj.setJugadorSecundario(null);
        }

        obj.setIdEvento(null);
        obj.setTimestampEvento(java.time.LocalDateTime.now());
        EventoPartido saved = repository.save(obj);

        adjustScoreForEvent(partido, equipo.getIdEquipo(), saved.getTipoEvento(), 1);
        return saved;
    }

    @Transactional
    @Override
    public EventoPartido update(Long id, EventoPartido obj) {
        EventoPartido existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));
        if (obj.getJugadorPrincipal() == null || obj.getJugadorPrincipal().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar jugadorPrincipal.");
        }
        obj.setJugadorPrincipal(usuarioRepository.findById(obj.getJugadorPrincipal().getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("No existe jugadorPrincipal con el ID indicado.")));
        if (obj.getJugadorSecundario() != null && obj.getJugadorSecundario().getIdUsuario() != null) {
            obj.setJugadorSecundario(usuarioRepository.findById(obj.getJugadorSecundario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorSecundario con el ID indicado.")));
        } else {
            obj.setJugadorSecundario(null);
        }
        existente.setPartido(obj.getPartido());
        existente.setEquipo(obj.getEquipo());
        existente.setJugadorPrincipal(obj.getJugadorPrincipal());
        existente.setJugadorSecundario(obj.getJugadorSecundario());
        existente.setTipoEvento(obj.getTipoEvento());
        existente.setMinuto(obj.getMinuto());
        existente.setObservacion(obj.getObservacion());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        EventoPartido existente = this.findById(id);
        if (existente.getPartido() != null && existente.getEquipo() != null) {
            adjustScoreForEvent(existente.getPartido(), existente.getEquipo().getIdEquipo(), existente.getTipoEvento(), -1);
        }
        repository.delete(existente);
    }

    private void adjustScoreForEvent(Partido partido, Long teamId, EventoPartido.TipoEvento type, int delta) {
        if (partido == null || teamId == null || type == null) return;
        boolean isGoal = type == EventoPartido.TipoEvento.GOL || type == EventoPartido.TipoEvento.GOL_PENAL;
        boolean isOwnGoal = type == EventoPartido.TipoEvento.AUTOGOL;
        if (!isGoal && !isOwnGoal) return;

        boolean isLocal = partido.getEquipoLocal() != null && teamId.equals(partido.getEquipoLocal().getIdEquipo());
        boolean isAway = partido.getEquipoVisitante() != null && teamId.equals(partido.getEquipoVisitante().getIdEquipo());
        if (!isLocal && !isAway) return;

        int localGoals = partido.getGolesLocal() == null ? 0 : partido.getGolesLocal();
        int awayGoals = partido.getGolesVisitante() == null ? 0 : partido.getGolesVisitante();

        if ((isGoal && isLocal) || (isOwnGoal && isAway)) {
            partido.setGolesLocal(Math.max(0, localGoals + delta));
        } else {
            partido.setGolesVisitante(Math.max(0, awayGoals + delta));
        }
        partidoRepository.save(partido);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<EventoPartido> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<EventoPartido> listarPorEquipo(Long idEquipo, Pageable pageable) {
        return repository.findByEquipo_IdEquipo(idEquipo, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<EventoPartido> listarPorJugadorPrincipal(Long idJugadorPrincipal, Pageable pageable) {
        return repository.findByJugadorPrincipal_IdUsuario(idJugadorPrincipal, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<EventoPartido> listarPorJugadorSecundario(Long idJugadorSecundario, Pageable pageable) {
        return repository.findByJugadorSecundario_IdUsuario(idJugadorSecundario, pageable);
    }
}
