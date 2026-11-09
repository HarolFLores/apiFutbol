package com.example.apifutbol.service;

import com.example.apifutbol.entity.LocalDeportivo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LocalDeportivoService {
    Page<LocalDeportivo> findAll(Pageable pageable);
    LocalDeportivo findById(Long id);
    LocalDeportivo create(LocalDeportivo obj);
    LocalDeportivo update(Long id, LocalDeportivo obj);
    void delete(Long id);
    Page<LocalDeportivo> listarPorPropietario(Long idPropietario, Pageable pageable);
}
