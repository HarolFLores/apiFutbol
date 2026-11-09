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
    @Override
    public Partido update(Long id, Partido obj) {
        Partido existente = this.findById(id);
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
        existente.setCreador(obj.getCreador());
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
