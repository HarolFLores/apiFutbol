package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.DesignacionArbitro;
import com.example.apifutbol.repository.DesignacionArbitroRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.service.DesignacionArbitroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DesignacionArbitroServiceImpl implements DesignacionArbitroService {

    @Autowired
    private DesignacionArbitroRepository repository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public DesignacionArbitro findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("DesignacionArbitro no encontrado."));
    }

    @Transactional
    @Override
    public DesignacionArbitro create(DesignacionArbitro obj) {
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
        obj.setIdDesignacion(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public DesignacionArbitro update(Long id, DesignacionArbitro obj) {
        DesignacionArbitro existente = this.findById(id);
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
        existente.setPartido(obj.getPartido());
        existente.setArbitro(obj.getArbitro());
        existente.setMontoHonorario(obj.getMontoHonorario());
        existente.setEstadoAceptacion(obj.getEstadoAceptacion());
        existente.setEstadoPagoHonorario(obj.getEstadoPagoHonorario());
        existente.setFechaPago(obj.getFechaPago());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        DesignacionArbitro existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> listarPorArbitro(Long idArbitro, Pageable pageable) {
        return repository.findByArbitro_IdArbitro(idArbitro, pageable);
    }
}
