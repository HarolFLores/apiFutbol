package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.NotificacionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionServiceImpl implements NotificacionService {

    @Autowired
    private NotificacionRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Notificacion> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Notificacion findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notificacion no encontrado."));
    }

    @Transactional
    @Override
    public Notificacion create(Notificacion obj) {
        if (obj.getUsuarioDestino() == null || obj.getUsuarioDestino().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioDestino.");
        }
        if (obj.getUsuarioDestino() != null) {
            obj.setUsuarioDestino(usuarioRepository.findById(obj.getUsuarioDestino().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioDestino con el ID indicado.")));
        }
        obj.setIdNotificacion(null);
        obj.setFechaCreacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public Notificacion update(Long id, Notificacion obj) {
        Notificacion existente = this.findById(id);
        if (obj.getUsuarioDestino() == null || obj.getUsuarioDestino().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioDestino.");
        }
        if (obj.getUsuarioDestino() != null) {
            obj.setUsuarioDestino(usuarioRepository.findById(obj.getUsuarioDestino().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioDestino con el ID indicado.")));
        }
        existente.setUsuarioDestino(obj.getUsuarioDestino());
        existente.setTitulo(obj.getTitulo());
        existente.setCuerpo(obj.getCuerpo());
        existente.setTipoNotificacion(obj.getTipoNotificacion());
        existente.setRutaNavegacion(obj.getRutaNavegacion());
        existente.setLeido(obj.getLeido());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Notificacion existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Notificacion> listarPorUsuarioDestino(Long idUsuarioDestino, Pageable pageable) {
        return repository.findByUsuarioDestino_IdUsuario(idUsuarioDestino, pageable);
    }
}
