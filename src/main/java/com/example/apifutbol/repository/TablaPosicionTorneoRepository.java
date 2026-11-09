package com.example.apifutbol.repository;

import com.example.apifutbol.entity.TablaPosicionTorneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TablaPosicionTorneoRepository extends JpaRepository<TablaPosicionTorneo, TablaPosicionTorneo.TablaPosicionTorneoId> {
    Page<TablaPosicionTorneo> findByTorneo_IdTorneo(Long idTorneo, Pageable pageable);
    Page<TablaPosicionTorneo> findByEquipo_IdEquipo(Long idEquipo, Pageable pageable);
}
