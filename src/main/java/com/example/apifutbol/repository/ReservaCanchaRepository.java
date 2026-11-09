package com.example.apifutbol.repository;

import com.example.apifutbol.entity.ReservaCancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservaCanchaRepository extends JpaRepository<ReservaCancha, Long> {
    Page<ReservaCancha> findByCancha_IdCancha(Long idCancha, Pageable pageable);
    Page<ReservaCancha> findByUsuarioReserva_IdUsuario(Long idUsuarioReserva, Pageable pageable);
}
