package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.EventoPartido;
import com.example.apifutbol.repository.EventoPartidoRepository;
import com.example.apifutbol.repository.EquipoRepository;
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
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        if (obj.getEquipo() != null) {
            obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));
        }
        if (obj.getJugadorPrincipal() == null || obj.getJugadorPrincipal().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar jugadorPrincipal.");
        }
        if (obj.getJugadorPrincipal() != null) {
            obj.setJugadorPrincipal(usuarioRepository.findById(obj.getJugadorPrincipal().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorPrincipal con el ID indicado.")));
        }
        if (obj.getJugadorSecundario() != null) {
            obj.setJugadorSecundario(usuarioRepository.findById(obj.getJugadorSecundario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorSecundario con el ID indicado.")));
        }
        obj.setIdEvento(null);
        obj.setTimestampEvento(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public EventoPartido update(Long id, EventoPartido obj) {
        EventoPartido existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        if (obj.getEquipo() != null) {
            obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));
        }
        if (obj.getJugadorPrincipal() == null || obj.getJugadorPrincipal().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar jugadorPrincipal.");
        }
        if (obj.getJugadorPrincipal() != null) {
            obj.setJugadorPrincipal(usuarioRepository.findById(obj.getJugadorPrincipal().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorPrincipal con el ID indicado.")));
        }
        if (obj.getJugadorSecundario() != null) {
            obj.setJugadorSecundario(usuarioRepository.findById(obj.getJugadorSecundario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe jugadorSecundario con el ID indicado.")));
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
        repository.delete(existente);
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
