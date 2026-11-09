package com.example.apifutbol.repository;

import com.example.apifutbol.entity.DesignacionArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignacionArbitroRepository extends JpaRepository<DesignacionArbitro, Long> {
    Page<DesignacionArbitro> findByPartido_IdPartido(Long idPartido, Pageable pageable);
    Page<DesignacionArbitro> findByArbitro_IdArbitro(Long idArbitro, Pageable pageable);
}
