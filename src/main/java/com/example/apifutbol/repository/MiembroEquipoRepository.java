package com.example.apifutbol.repository;

import com.example.apifutbol.entity.MiembroEquipo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface MiembroEquipoRepository extends JpaRepository<MiembroEquipo, Long> {
    List<MiembroEquipo> findByEquipo_IdEquipo(Long idEquipo);
    long countByEquipo_IdEquipo(Long idEquipo);
    boolean existsByEquipo_IdEquipoAndUsuario_IdUsuario(Long idEquipo, Long idUsuario);
    boolean existsByEquipo_IdEquipoAndUsuario_IdUsuarioAndRolEnEquipoAndEstadoMembresia(
            Long idEquipo, Long idUsuario, MiembroEquipo.RolEnEquipo rol, MiembroEquipo.EstadoMembresia estado);
    Optional<MiembroEquipo> findByEquipo_IdEquipoAndUsuario_IdUsuario(Long idEquipo, Long idUsuario);

    @EntityGraph(attributePaths = {"equipo", "equipo.capitan", "usuario"})
    List<MiembroEquipo> findByUsuario_IdUsuarioAndEstadoMembresiaAndOrigenMembresiaOrderByFechaIngresoDesc(
            Long userId, MiembroEquipo.EstadoMembresia state, String origin);
}
