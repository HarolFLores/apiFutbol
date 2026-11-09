package com.example.apifutbol.service;

import com.example.apifutbol.entity.InscripcionTorneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InscripcionTorneoService {
    Page<InscripcionTorneo> findAll(Pageable pageable);
    InscripcionTorneo findById(Long id);
    InscripcionTorneo create(InscripcionTorneo obj);
    InscripcionTorneo update(Long id, InscripcionTorneo obj);
    void delete(Long id);
    Page<InscripcionTorneo> listarPorTorneo(Long idTorneo, Pageable pageable);
    Page<InscripcionTorneo> listarPorEquipo(Long idEquipo, Pageable pageable);
}
