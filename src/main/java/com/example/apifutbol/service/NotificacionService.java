package com.example.apifutbol.service;

import com.example.apifutbol.entity.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificacionService {
    Page<Notificacion> findAll(Pageable pageable);
    Notificacion findById(Long id);
    Notificacion create(Notificacion obj);
    Notificacion update(Long id, Notificacion obj);
    void delete(Long id);
    Page<Notificacion> listarPorUsuarioDestino(Long idUsuarioDestino, Pageable pageable);
}
