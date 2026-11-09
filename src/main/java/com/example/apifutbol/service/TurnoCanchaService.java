package com.example.apifutbol.service;

import com.example.apifutbol.entity.TurnoCancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TurnoCanchaService {
    Page<TurnoCancha> findAll(Pageable pageable);
    TurnoCancha findById(Long id);
    TurnoCancha create(TurnoCancha obj);
    TurnoCancha update(Long id, TurnoCancha obj);
    void delete(Long id);
    Page<TurnoCancha> listarPorCancha(Long idCancha, Pageable pageable);
}
