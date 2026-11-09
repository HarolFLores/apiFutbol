package com.example.apifutbol.service;

import com.example.apifutbol.entity.RetoApuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RetoApuestaService {
    Page<RetoApuesta> findAll(Pageable pageable);
    RetoApuesta findById(Long id);
    RetoApuesta create(RetoApuesta obj);
    RetoApuesta update(Long id, RetoApuesta obj);
    void delete(Long id);
    Page<RetoApuesta> listarPorPartido(Long idPartido, Pageable pageable);
    Page<RetoApuesta> listarPorCreador(Long idCreador, Pageable pageable);
}
