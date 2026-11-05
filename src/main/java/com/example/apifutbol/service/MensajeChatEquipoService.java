package com.example.apifutbol.service;

import com.example.apifutbol.entity.MensajeChatEquipo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MensajeChatEquipoService {
    Page<MensajeChatEquipo> listarMensajesPorEquipo(Long idEquipo, Pageable pageable);
    MensajeChatEquipo enviarMensaje(MensajeChatEquipo mensaje);
    void eliminarMensaje(Long idMensaje);
}
