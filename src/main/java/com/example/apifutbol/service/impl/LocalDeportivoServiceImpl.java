package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.LocalDeportivo;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.LocalDeportivoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocalDeportivoServiceImpl implements LocalDeportivoService {

    @Autowired
    private LocalDeportivoRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<LocalDeportivo> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public LocalDeportivo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("LocalDeportivo no encontrado."));
    }

    @Transactional
    @Override
    public LocalDeportivo create(LocalDeportivo obj) {
        if (obj.getPropietario() == null || obj.getPropietario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar propietario.");
        }
        if (obj.getPropietario() != null) {
            obj.setPropietario(usuarioRepository.findById(obj.getPropietario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe propietario con el ID indicado.")));
        }
        obj.setIdLocal(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public LocalDeportivo update(Long id, LocalDeportivo obj) {
        LocalDeportivo existente = this.findById(id);
        if (obj.getPropietario() == null || obj.getPropietario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar propietario.");
        }
        if (obj.getPropietario() != null) {
            obj.setPropietario(usuarioRepository.findById(obj.getPropietario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe propietario con el ID indicado.")));
        }
        existente.setPropietario(obj.getPropietario());
        existente.setNombreComercial(obj.getNombreComercial());
        existente.setRuc(obj.getRuc());
        existente.setDireccion(obj.getDireccion());
        existente.setLatitud(obj.getLatitud());
        existente.setLongitud(obj.getLongitud());
        existente.setTelefonoContacto(obj.getTelefonoContacto());
        existente.setTieneEstacionamiento(obj.getTieneEstacionamiento());
        existente.setTieneDuchas(obj.getTieneDuchas());
        existente.setTieneKiosco(obj.getTieneKiosco());
        existente.setFotoPortadaUrl(obj.getFotoPortadaUrl());
        existente.setCalificacionPromedio(obj.getCalificacionPromedio());
        existente.setEstado(obj.getEstado());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        LocalDeportivo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<LocalDeportivo> listarPorPropietario(Long idPropietario, Pageable pageable) {
        return repository.findByPropietario_IdUsuario(idPropietario, pageable);
    }
}
