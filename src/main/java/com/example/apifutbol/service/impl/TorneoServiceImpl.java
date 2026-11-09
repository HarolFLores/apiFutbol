package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Torneo;
import com.example.apifutbol.repository.TorneoRepository;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.TorneoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TorneoServiceImpl implements TorneoService {

    @Autowired
    private TorneoRepository repository;

    @Autowired
    private LocalDeportivoRepository localDeportivoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Torneo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Torneo no encontrado."));
    }

    @Transactional
    @Override
    public Torneo create(Torneo obj) {
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        if (obj.getOrganizador() == null || obj.getOrganizador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar organizador.");
        }
        if (obj.getOrganizador() != null) {
            obj.setOrganizador(usuarioRepository.findById(obj.getOrganizador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe organizador con el ID indicado.")));
        }
        obj.setIdTorneo(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public Torneo update(Long id, Torneo obj) {
        Torneo existente = this.findById(id);
        if (obj.getLocal() == null || obj.getLocal().getIdLocal() == null) {
            throw new IllegalArgumentException("Debe indicar local.");
        }
        if (obj.getLocal() != null) {
            obj.setLocal(localDeportivoRepository.findById(obj.getLocal().getIdLocal())
                    .orElseThrow(() -> new IllegalArgumentException("No existe local con el ID indicado.")));
        }
        if (obj.getOrganizador() == null || obj.getOrganizador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar organizador.");
        }
        if (obj.getOrganizador() != null) {
            obj.setOrganizador(usuarioRepository.findById(obj.getOrganizador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe organizador con el ID indicado.")));
        }
        existente.setLocal(obj.getLocal());
        existente.setOrganizador(obj.getOrganizador());
        existente.setNombre(obj.getNombre());
        existente.setDescripcion(obj.getDescripcion());
        existente.setModalidad(obj.getModalidad());
        existente.setFormato(obj.getFormato());
        existente.setMaxEquipos(obj.getMaxEquipos());
        existente.setCostoInscripcion(obj.getCostoInscripcion());
        existente.setPremioCampeon(obj.getPremioCampeon());
        existente.setFechaInicio(obj.getFechaInicio());
        existente.setFechaFin(obj.getFechaFin());
        existente.setEstado(obj.getEstado());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Torneo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> listarPorLocal(Long idLocal, Pageable pageable) {
        return repository.findByLocal_IdLocal(idLocal, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Torneo> listarPorOrganizador(Long idOrganizador, Pageable pageable) {
        return repository.findByOrganizador_IdUsuario(idOrganizador, pageable);
    }
}
