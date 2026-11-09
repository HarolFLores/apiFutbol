package com.example.apifutbol.service;

import com.example.apifutbol.entity.Cancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CanchaService {
    Page<Cancha> findAll(Pageable pageable);
    Cancha findById(Long id);
    Cancha create(Cancha obj);
    Cancha update(Long id, Cancha obj);
    void delete(Long id);
    Page<Cancha> listarPorLocal(Long idLocal, Pageable pageable);
}
