package com.example.apifutbol.repository;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisponibilidadArbitroRepository extends JpaRepository<DisponibilidadArbitro, Long> {
    Page<DisponibilidadArbitro> findByArbitro_IdArbitro(Long idArbitro, Pageable pageable);
}
