package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Torneo;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TorneoRepository extends JpaRepository<Torneo, Long> {
    Page<Torneo> findByEstadoAprobacionAndEstadoNot(Torneo.EstadoAprobacion approval, Torneo.Estado estado, Pageable pageable);
    Page<Torneo> findByLocal_IdLocal(Long idLocal, Pageable pageable);
    Page<Torneo> findByLocal_IdLocalAndEstadoAprobacionAndEstadoNot(Long idLocal, Torneo.EstadoAprobacion approval, Torneo.Estado estado, Pageable pageable);
    Page<Torneo> findByOrganizador_IdUsuario(Long idOrganizador, Pageable pageable);
    Page<Torneo> findByOrganizador_IdUsuarioAndEstadoNot(Long idOrganizador, Torneo.Estado estado, Pageable pageable);
    List<Torneo> findByEstadoAndFechaLimiteInscripcionLessThanEqual(Torneo.Estado estado, LocalDateTime fecha);
}
