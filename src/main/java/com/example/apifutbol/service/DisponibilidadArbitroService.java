package com.example.apifutbol.service;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DisponibilidadArbitroService {
    Page<DisponibilidadArbitro> findAll(Pageable pageable);
    DisponibilidadArbitro findById(Long id);
    DisponibilidadArbitro create(DisponibilidadArbitro obj);
    DisponibilidadArbitro update(Long id, DisponibilidadArbitro obj);
    void delete(Long id);
    Page<DisponibilidadArbitro> listarPorArbitro(Long idArbitro, Pageable pageable);
}
