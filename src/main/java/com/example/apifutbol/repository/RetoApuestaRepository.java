package com.example.apifutbol.repository;

import com.example.apifutbol.entity.RetoApuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RetoApuestaRepository extends JpaRepository<RetoApuesta, Long> {
    Page<RetoApuesta> findByPartido_IdPartido(Long idPartido, Pageable pageable);
    Page<RetoApuesta> findByCreador_IdUsuario(Long idCreador, Pageable pageable);
}
