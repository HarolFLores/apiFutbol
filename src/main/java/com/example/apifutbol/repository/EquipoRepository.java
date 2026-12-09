package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Equipo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    List<Equipo> findByCapitan_IdUsuario(Long idUsuario);

    @Query("SELECT e FROM Equipo e WHERE :search IS NULL OR LOWER(e.nombre) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Equipo> findAllWithSearch(@Param("search") String search, Pageable pageable);

    @EntityGraph(attributePaths = {"capitan", "miembros", "miembros.usuario"})
    @Query("SELECT DISTINCT e FROM Equipo e LEFT JOIN e.miembros m " +
            "WHERE e.capitan.idUsuario = :userId OR (m.usuario.idUsuario = :userId AND m.estadoMembresia = :active)")
    List<Equipo> findMembershipsForUser(@Param("userId") Long userId,
            @Param("active") com.example.apifutbol.entity.MiembroEquipo.EstadoMembresia active);

    @EntityGraph(attributePaths = {"capitan", "miembros", "miembros.usuario"})
    @Query("SELECT DISTINCT e FROM Equipo e WHERE e.idEquipo = :id")
    java.util.Optional<Equipo> findDetailedById(@Param("id") Long id);
}
