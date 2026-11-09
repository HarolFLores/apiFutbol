package com.example.apifutbol.repository;

import com.example.apifutbol.entity.ActaPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActaPartidoRepository extends JpaRepository<ActaPartido, Long> {
    Page<ActaPartido> findByPartido_IdPartido(Long idPartido, Pageable pageable);
    Page<ActaPartido> findByArbitro_IdArbitro(Long idArbitro, Pageable pageable);
    Page<ActaPartido> findByWalkoverEquipo_IdEquipo(Long walkoverEquipoId, Pageable pageable);
}
