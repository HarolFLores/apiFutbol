package com.example.apifutbol.repository;

import com.example.apifutbol.entity.InscripcionTorneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InscripcionTorneoRepository extends JpaRepository<InscripcionTorneo, Long> {
    Page<InscripcionTorneo> findByTorneo_IdTorneo(Long idTorneo, Pageable pageable);
    Page<InscripcionTorneo> findByEquipo_IdEquipo(Long idEquipo, Pageable pageable);
}
