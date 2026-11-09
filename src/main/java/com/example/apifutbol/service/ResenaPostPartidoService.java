package com.example.apifutbol.service;

import com.example.apifutbol.entity.ResenaPostPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ResenaPostPartidoService {
    Page<ResenaPostPartido> findAll(Pageable pageable);
    ResenaPostPartido findById(Long id);
    ResenaPostPartido create(ResenaPostPartido obj);
    ResenaPostPartido update(Long id, ResenaPostPartido obj);
    void delete(Long id);
    Page<ResenaPostPartido> listarPorPartido(Long idPartido, Pageable pageable);
    Page<ResenaPostPartido> listarPorEvaluador(Long idEvaluador, Pageable pageable);
    Page<ResenaPostPartido> listarPorArbitroEvaluado(Long idArbitroEvaluado, Pageable pageable);
    Page<ResenaPostPartido> listarPorCanchaEvaluada(Long idCanchaEvaluada, Pageable pageable);
    Page<ResenaPostPartido> listarPorEquipoRivalEvaluado(Long idEquipoRivalEvaluado, Pageable pageable);
}
