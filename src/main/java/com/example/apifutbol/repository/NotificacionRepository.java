package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    Page<Notificacion> findByUsuarioDestino_IdUsuario(Long idUsuarioDestino, Pageable pageable);
}
