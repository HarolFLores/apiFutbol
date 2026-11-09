package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Partido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartidoRepository extends JpaRepository<Partido, Long> {
    Page<Partido> findByCreador_IdUsuario(Long idCreador, Pageable pageable);
    Page<Partido> findByEquipoLocal_IdEquipo(Long idEquipoLocal, Pageable pageable);
    Page<Partido> findByEquipoVisitante_IdEquipo(Long idEquipoVisitante, Pageable pageable);
    Page<Partido> findByReserva_IdReserva(Long idReserva, Pageable pageable);
    Page<Partido> findByTorneo_IdTorneo(Long idTorneo, Pageable pageable);
    Page<Partido> findByArbitro_IdArbitro(Long idArbitro, Pageable pageable);
    Page<Partido> findByJugadorMvp_IdUsuario(Long idJugadorMvp, Pageable pageable);
}
