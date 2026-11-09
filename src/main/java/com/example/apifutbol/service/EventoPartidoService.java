package com.example.apifutbol.service;

import com.example.apifutbol.entity.EventoPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EventoPartidoService {
    Page<EventoPartido> findAll(Pageable pageable);
    EventoPartido findById(Long id);
    EventoPartido create(EventoPartido obj);
    EventoPartido update(Long id, EventoPartido obj);
    void delete(Long id);
    Page<EventoPartido> listarPorPartido(Long idPartido, Pageable pageable);
    Page<EventoPartido> listarPorEquipo(Long idEquipo, Pageable pageable);
    Page<EventoPartido> listarPorJugadorPrincipal(Long idJugadorPrincipal, Pageable pageable);
    Page<EventoPartido> listarPorJugadorSecundario(Long idJugadorSecundario, Pageable pageable);
}
