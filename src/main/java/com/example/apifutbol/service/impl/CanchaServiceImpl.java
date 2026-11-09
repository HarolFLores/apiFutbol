package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Cancha;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.service.CanchaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CanchaServiceImpl implements CanchaService {

    @Autowired
    private CanchaRepository repository;

    @Autowired
    private LocalDeportivoRepository localDeportivoRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Cancha> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Cancha findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cancha no encontrado."));
    }

    @Transactional
    @Override
    public Cancha create(Cancha obj) {
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        obj.setIdCancha(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public Cancha update(Long id, Cancha obj) {
        Cancha existente = this.findById(id);
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        existente.setLocal(obj.getLocal());
        existente.setNombreCancha(obj.getNombreCancha());
        existente.setModalidad(obj.getModalidad());
        existente.setTipoSuperficie(obj.getTipoSuperficie());
        existente.setTechada(obj.getTechada());
        existente.setPrecioBaseHora(obj.getPrecioBaseHora());
        existente.setEstado(obj.getEstado());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Cancha existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Cancha> listarPorLocal(Long idLocal, Pageable pageable) {
        return repository.findByLocal_IdLocal(idLocal, pageable);
    }
}
