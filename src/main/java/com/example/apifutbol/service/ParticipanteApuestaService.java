package com.example.apifutbol.service;

import com.example.apifutbol.entity.ParticipanteApuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ParticipanteApuestaService {
    Page<ParticipanteApuesta> findAll(Pageable pageable);
    ParticipanteApuesta findById(Long id);
    ParticipanteApuesta create(ParticipanteApuesta obj);
    ParticipanteApuesta update(Long id, ParticipanteApuesta obj);
    void delete(Long id);
    Page<ParticipanteApuesta> listarPorApuesta(Long idApuesta, Pageable pageable);
    Page<ParticipanteApuesta> listarPorUsuario(Long idUsuario, Pageable pageable);
}
