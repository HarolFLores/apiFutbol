package com.example.apifutbol.repository;

import com.example.apifutbol.entity.MensajeChatEquipo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MensajeChatEquipoRepository extends JpaRepository<MensajeChatEquipo, Long> {
    Page<MensajeChatEquipo> findByEquipo_IdEquipoOrderByFechaEnvioDesc(Long idEquipo, Pageable pageable);
}
