package com.example.apifutbol.service;

import com.example.apifutbol.entity.ActaPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ActaPartidoService {
    Page<ActaPartido> findAll(Pageable pageable);
    ActaPartido findById(Long id);
    ActaPartido create(ActaPartido obj);
    ActaPartido update(Long id, ActaPartido obj);
    void delete(Long id);
    Page<ActaPartido> listarPorPartido(Long idPartido, Pageable pageable);
    Page<ActaPartido> listarPorArbitro(Long idArbitro, Pageable pageable);
    Page<ActaPartido> listarPorWalkoverEquipo(Long walkoverEquipoId, Pageable pageable);
}
