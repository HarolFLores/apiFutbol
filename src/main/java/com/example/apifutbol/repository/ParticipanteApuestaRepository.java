package com.example.apifutbol.repository;

import com.example.apifutbol.entity.ParticipanteApuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipanteApuestaRepository extends JpaRepository<ParticipanteApuesta, Long> {
    Page<ParticipanteApuesta> findByApuesta_IdApuesta(Long idApuesta, Pageable pageable);
    Page<ParticipanteApuesta> findByUsuario_IdUsuario(Long idUsuario, Pageable pageable);
}
