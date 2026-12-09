package com.example.apifutbol.service;

import com.example.apifutbol.entity.Partido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PartidoService {
    Page<Partido> findAll(Pageable pageable);
    Partido findById(Long id);
    Partido create(Partido obj);
    Partido update(Long id, Partido obj, Long actorId);
    void delete(Long id);
    Page<Partido> listarPorCreador(Long idCreador, Pageable pageable);
    Page<Partido> listarPorEquipoLocal(Long idEquipoLocal, Pageable pageable);
    Page<Partido> listarPorEquipoVisitante(Long idEquipoVisitante, Pageable pageable);
    Page<Partido> listarPorReserva(Long idReserva, Pageable pageable);
    Page<Partido> listarPorTorneo(Long idTorneo, Pageable pageable);
    Page<Partido> listarPorArbitro(Long idArbitro, Pageable pageable);
    Page<Partido> listarPorJugadorMvp(Long idJugadorMvp, Pageable pageable);
}
