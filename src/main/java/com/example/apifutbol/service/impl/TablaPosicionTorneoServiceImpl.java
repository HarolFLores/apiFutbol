package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.TablaPosicionTorneo;
import com.example.apifutbol.repository.TablaPosicionTorneoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.service.TablaPosicionTorneoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class TablaPosicionTorneoServiceImpl implements TablaPosicionTorneoService {

    @Autowired
    private TablaPosicionTorneoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private TorneoRepository torneoRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    @Override
    public Page<TablaPosicionTorneo> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public TablaPosicionTorneo findById(Long idTorneo, Long idEquipo) {
        return repository.findById(new TablaPosicionTorneo.TablaPosicionTorneoId(idTorneo, idEquipo))
                .orElseThrow(() -> new RuntimeException("TablaPosicionTorneo no encontrado."));
    }

    @Transactional
    @Override
    public TablaPosicionTorneo create(TablaPosicionTorneo obj) {
        if (obj.getTorneo() == null || obj.getTorneo().getIdTorneo() == null) {
            throw new IllegalArgumentException("Debe indicar torneo.");
        }
        if (obj.getTorneo() != null) {
            obj.setTorneo(torneoRepository.findById(obj.getTorneo().getIdTorneo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe torneo con el ID indicado.")));
        }
        if (obj.getEquipo() == null || obj.getEquipo().getIdEquipo() == null) {
            throw new IllegalArgumentException("Debe indicar equipo.");
        }
        if (obj.getEquipo() != null) {
            obj.setEquipo(equipoRepository.findById(obj.getEquipo().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipo con el ID indicado.")));
        }
        obj.setId(new TablaPosicionTorneo.TablaPosicionTorneoId(obj.getTorneo().getIdTorneo(), obj.getEquipo().getIdEquipo()));
        if (repository.existsById(obj.getId())) {
            throw new IllegalArgumentException("El equipo ya tiene una posición en este torneo.");
        }
        TablaPosicionTorneo guardado = repository.saveAndFlush(obj);
        entityManager.refresh(guardado);
        return guardado;
    }

    @Transactional
    @Override
    public TablaPosicionTorneo update(Long idTorneo, Long idEquipo, TablaPosicionTorneo obj) {
        TablaPosicionTorneo existente = this.findById(idTorneo, idEquipo);
        existente.setPartidosJugados(obj.getPartidosJugados());
        existente.setGanados(obj.getGanados());
        existente.setEmpatados(obj.getEmpatados());
        existente.setPerdidos(obj.getPerdidos());
        existente.setGolesFavor(obj.getGolesFavor());
        existente.setGolesContra(obj.getGolesContra());
        existente.setPuntos(obj.getPuntos());
        repository.flush();
        entityManager.refresh(existente);
        return existente;
    }

    @Transactional
    @Override
    public void delete(Long idTorneo, Long idEquipo) {
        TablaPosicionTorneo existente = this.findById(idTorneo, idEquipo);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<TablaPosicionTorneo> listarPorTorneo(Long idTorneo, Pageable pageable) {
        return repository.findByTorneo_IdTorneo(idTorneo, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<TablaPosicionTorneo> listarPorEquipo(Long idEquipo, Pageable pageable) {
        return repository.findByEquipo_IdEquipo(idEquipo, pageable);
    }
}
