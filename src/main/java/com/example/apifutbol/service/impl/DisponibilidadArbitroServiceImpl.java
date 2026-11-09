package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import com.example.apifutbol.repository.DisponibilidadArbitroRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.service.DisponibilidadArbitroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisponibilidadArbitroServiceImpl implements DisponibilidadArbitroService {

    @Autowired
    private DisponibilidadArbitroRepository repository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<DisponibilidadArbitro> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public DisponibilidadArbitro findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("DisponibilidadArbitro no encontrado."));
    }

    @Transactional
    @Override
    public DisponibilidadArbitro create(DisponibilidadArbitro obj) {
        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        obj.setIdDisponibilidad(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public DisponibilidadArbitro update(Long id, DisponibilidadArbitro obj) {
        DisponibilidadArbitro existente = this.findById(id);
        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        if (obj.getArbitro() != null) {
            obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));
        }
        existente.setArbitro(obj.getArbitro());
        existente.setFecha(obj.getFecha());
        existente.setHoraInicio(obj.getHoraInicio());
        existente.setHoraFin(obj.getHoraFin());
        existente.setEstado(obj.getEstado());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        DisponibilidadArbitro existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<DisponibilidadArbitro> listarPorArbitro(Long idArbitro, Pageable pageable) {
        return repository.findByArbitro_IdArbitro(idArbitro, pageable);
    }
}
