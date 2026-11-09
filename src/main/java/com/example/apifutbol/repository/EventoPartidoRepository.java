package com.example.apifutbol.repository;

import com.example.apifutbol.entity.EventoPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoPartidoRepository extends JpaRepository<EventoPartido, Long> {
    Page<EventoPartido> findByPartido_IdPartido(Long idPartido, Pageable pageable);
    Page<EventoPartido> findByEquipo_IdEquipo(Long idEquipo, Pageable pageable);
    Page<EventoPartido> findByJugadorPrincipal_IdUsuario(Long idJugadorPrincipal, Pageable pageable);
    Page<EventoPartido> findByJugadorSecundario_IdUsuario(Long idJugadorSecundario, Pageable pageable);
}
