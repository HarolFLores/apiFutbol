package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Torneo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TorneoRepository extends JpaRepository<Torneo, Long> {
    Page<Torneo> findByLocal_IdLocal(Long idLocal, Pageable pageable);
    Page<Torneo> findByOrganizador_IdUsuario(Long idOrganizador, Pageable pageable);
}
