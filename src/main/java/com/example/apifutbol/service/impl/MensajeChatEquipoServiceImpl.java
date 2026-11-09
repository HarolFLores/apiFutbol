package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.MensajeChatEquipo;
import com.example.apifutbol.repository.MensajeChatEquipoRepository;
import com.example.apifutbol.service.MensajeChatEquipoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;


@Service
public class MensajeChatEquipoServiceImpl implements MensajeChatEquipoService {
    @Autowired
    private MensajeChatEquipoRepository repository;

    @Transactional(readOnly = true)
    @Override
    public Page<MensajeChatEquipo> listarMensajesPorEquipo(Long idEquipo, Pageable pageable) {
        return repository.findByEquipo_IdEquipoOrderByFechaEnvioDesc(idEquipo, pageable);
    }

    @Transactional
    @Override
    public MensajeChatEquipo enviarMensaje(MensajeChatEquipo mensaje) {
        mensaje.setFechaEnvio(LocalDateTime.now());
        return repository.save(mensaje);
    }

    @Transactional
    @Override
    public void eliminarMensaje(Long idMensaje) {
        MensajeChatEquipo mensaje = repository.findById(idMensaje)
                .orElseThrow(() -> new RuntimeException("Mensaje no encontrado con ID: " + idMensaje));
        repository.delete(mensaje);
    }

    @Transactional(readOnly = true)
    @Override
    public MensajeChatEquipo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Mensaje no encontrado con ID: " + id));
    }

    @Transactional
    @Override
    public MensajeChatEquipo update(Long id, MensajeChatEquipo obj) {
        MensajeChatEquipo existente = this.findById(id);
        existente.setMensaje(obj.getMensaje());
        existente.setTipoMensaje(obj.getTipoMensaje());
        existente.setAdjuntoUrl(obj.getAdjuntoUrl());
        return repository.save(existente);
    }
}
