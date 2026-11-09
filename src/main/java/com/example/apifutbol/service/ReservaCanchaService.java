package com.example.apifutbol.service;

import com.example.apifutbol.entity.ReservaCancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReservaCanchaService {
    Page<ReservaCancha> findAll(Pageable pageable);
    ReservaCancha findById(Long id);
    ReservaCancha create(ReservaCancha obj);
    ReservaCancha update(Long id, ReservaCancha obj);
    void delete(Long id);
    Page<ReservaCancha> listarPorCancha(Long idCancha, Pageable pageable);
    Page<ReservaCancha> listarPorUsuarioReserva(Long idUsuarioReserva, Pageable pageable);
}
