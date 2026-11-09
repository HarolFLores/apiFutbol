package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.ActaPartido;
import com.example.apifutbol.repository.ActaPartidoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.service.ActaPartidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActaPartidoServiceImpl implements ActaPartidoService {

    @Autowired
    private ActaPartidoRepository repository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<ActaPartido> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public ActaPartido findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ActaPartido no encontrado."));
    }

    @Transactional
    @Override
    public ActaPartido create(ActaPartido obj) {
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        if (obj.getWalkoverEquipo() != null) {
            obj.setWalkoverEquipo(equipoRepository.findById(obj.getWalkoverEquipo().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe walkoverEquipo con el ID indicado.")));
        }
        obj.setIdActa(null);
        obj.setFechaEmision(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public ActaPartido update(Long id, ActaPartido obj) {
        ActaPartido existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        if (obj.getWalkoverEquipo() != null) {
            obj.setWalkoverEquipo(equipoRepository.findById(obj.getWalkoverEquipo().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe walkoverEquipo con el ID indicado.")));
        }
        existente.setPartido(obj.getPartido());
        existente.setArbitro(obj.getArbitro());
        existente.setGolesLocalOficial(obj.getGolesLocalOficial());
        existente.setGolesVisitanteOficial(obj.getGolesVisitanteOficial());
        existente.setIncidencias(obj.getIncidencias());
        existente.setWalkoverEquipo(obj.getWalkoverEquipo());
        existente.setFirmadoCapitanLocal(obj.getFirmadoCapitanLocal());
        existente.setFirmadoCapitanVisitante(obj.getFirmadoCapitanVisitante());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ActaPartido existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ActaPartido> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ActaPartido> listarPorArbitro(Long idArbitro, Pageable pageable) {
        return repository.findByArbitro_IdArbitro(idArbitro, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ActaPartido> listarPorWalkoverEquipo(Long walkoverEquipoId, Pageable pageable) {
        return repository.findByWalkoverEquipo_IdEquipo(walkoverEquipoId, pageable);
    }
}
