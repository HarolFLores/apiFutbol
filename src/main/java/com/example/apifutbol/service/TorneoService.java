package com.example.apifutbol.service;

import com.example.apifutbol.entity.Torneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TorneoService {
    Page<Torneo> findAll(Pageable pageable);
    Torneo findById(Long id);
    Torneo create(Torneo obj);
    Torneo update(Long id, Torneo obj);
    void delete(Long id);
    Page<Torneo> listarPorLocal(Long idLocal, Pageable pageable);
    Page<Torneo> listarPorOrganizador(Long idOrganizador, Pageable pageable);
}
