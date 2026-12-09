package com.example.apifutbol.repository;

import com.example.apifutbol.entity.EquipoJugadorInvitado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EquipoJugadorInvitadoRepository extends JpaRepository<EquipoJugadorInvitado, Long> {
    List<EquipoJugadorInvitado> findByEquipo_IdEquipoOrderByIdInvitadoAsc(Long teamId);
    long countByEquipo_IdEquipo(Long teamId);
    Optional<EquipoJugadorInvitado> findByIdInvitadoAndEquipo_IdEquipo(Long guestId, Long teamId);
}
