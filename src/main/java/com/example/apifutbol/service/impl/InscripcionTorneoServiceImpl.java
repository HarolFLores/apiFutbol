package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.InscripcionTorneo;
import com.example.apifutbol.repository.InscripcionTorneoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.service.InscripcionTorneoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionTorneoServiceImpl implements InscripcionTorneoService {

    @Autowired
    private InscripcionTorneoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private TorneoRepository torneoRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public InscripcionTorneo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("InscripcionTorneo no encontrado."));
    }

    @Transactional
    @Override
    public InscripcionTorneo create(InscripcionTorneo obj) {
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
        obj.setIdInscripcion(null);
        obj.setFechaInscripcion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public InscripcionTorneo update(Long id, InscripcionTorneo obj) {
        InscripcionTorneo existente = this.findById(id);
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
        existente.setTorneo(obj.getTorneo());
        existente.setEquipo(obj.getEquipo());
        existente.setGrupo(obj.getGrupo());
        existente.setEstadoPago(obj.getEstadoPago());
        existente.setEstadoInscripcion(obj.getEstadoInscripcion());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        InscripcionTorneo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> listarPorTorneo(Long idTorneo, Pageable pageable) {
        return repository.findByTorneo_IdTorneo(idTorneo, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<InscripcionTorneo> listarPorEquipo(Long idEquipo, Pageable pageable) {
        return repository.findByEquipo_IdEquipo(idEquipo, pageable);
    }
}
