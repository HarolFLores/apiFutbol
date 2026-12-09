package com.example.apifutbol.repository;

import com.example.apifutbol.entity.InscripcionTorneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InscripcionTorneoRepository extends JpaRepository<InscripcionTorneo, Long> {
    Page<InscripcionTorneo> findByTorneo_IdTorneo(Long idTorneo, Pageable pageable);
    Page<InscripcionTorneo> findByEquipo_IdEquipo(Long idEquipo, Pageable pageable);
    long countByTorneo_IdTorneoAndEstadoInscripcion(Long idTorneo, InscripcionTorneo.EstadoInscripcion estado);
    long countByTorneo_IdTorneo(Long idTorneo);
    long countByTorneo_IdTorneoAndEstadoInscripcionIn(Long idTorneo, java.util.Collection<InscripcionTorneo.EstadoInscripcion> states);
    Optional<InscripcionTorneo> findByTorneo_IdTorneoAndEquipo_IdEquipo(Long tournamentId, Long teamId);

    @EntityGraph(attributePaths = {"torneo", "torneo.local", "torneo.canchas", "equipo", "equipo.capitan"})
    @Query("SELECT DISTINCT i FROM InscripcionTorneo i LEFT JOIN i.equipo.miembros member " +
            "WHERE i.equipo.capitan.idUsuario = :userId OR " +
            "(member.usuario.idUsuario = :userId AND member.estadoMembresia = com.example.apifutbol.entity.MiembroEquipo.EstadoMembresia.ACTIVO) " +
            "ORDER BY i.fechaInscripcion DESC")
    List<InscripcionTorneo> findAllForTeamMember(@Param("userId") Long userId);
}
