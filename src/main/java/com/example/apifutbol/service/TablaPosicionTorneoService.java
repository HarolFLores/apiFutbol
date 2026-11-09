package com.example.apifutbol.service;

import com.example.apifutbol.entity.TablaPosicionTorneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TablaPosicionTorneoService {
    Page<TablaPosicionTorneo> findAll(Pageable pageable);
    TablaPosicionTorneo findById(Long idTorneo, Long idEquipo);
    TablaPosicionTorneo create(TablaPosicionTorneo obj);
    TablaPosicionTorneo update(Long idTorneo, Long idEquipo, TablaPosicionTorneo obj);
    void delete(Long idTorneo, Long idEquipo);
    Page<TablaPosicionTorneo> listarPorTorneo(Long idTorneo, Pageable pageable);
    Page<TablaPosicionTorneo> listarPorEquipo(Long idEquipo, Pageable pageable);
}
