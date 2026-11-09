package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.ParticipanteApuesta;
import com.example.apifutbol.repository.ParticipanteApuestaRepository;
import com.example.apifutbol.repository.RetoApuestaRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.ParticipanteApuestaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParticipanteApuestaServiceImpl implements ParticipanteApuestaService {

    @Autowired
    private ParticipanteApuestaRepository repository;

    @Autowired
    private RetoApuestaRepository retoApuestaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<ParticipanteApuesta> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public ParticipanteApuesta findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ParticipanteApuesta no encontrado."));
    }

    @Transactional
    @Override
    public ParticipanteApuesta create(ParticipanteApuesta obj) {
        if (obj.getApuesta() == null || obj.getApuesta().getIdApuesta() == null) {
            throw new IllegalArgumentException("Debe indicar apuesta.");
        }
        if (obj.getApuesta() != null) {
            obj.setApuesta(retoApuestaRepository.findById(obj.getApuesta().getIdApuesta())
                    .orElseThrow(() -> new IllegalArgumentException("No existe apuesta con el ID indicado.")));
        }
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        if (obj.getUsuario() != null) {
            obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        }
        obj.setIdParticipacion(null);
        obj.setFechaParticipacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public ParticipanteApuesta update(Long id, ParticipanteApuesta obj) {
        ParticipanteApuesta existente = this.findById(id);
        if (obj.getApuesta() == null || obj.getApuesta().getIdApuesta() == null) {
            throw new IllegalArgumentException("Debe indicar apuesta.");
        }
        if (obj.getApuesta() != null) {
            obj.setApuesta(retoApuestaRepository.findById(obj.getApuesta().getIdApuesta())
                    .orElseThrow(() -> new IllegalArgumentException("No existe apuesta con el ID indicado.")));
        }
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        if (obj.getUsuario() != null) {
            obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        }
        existente.setApuesta(obj.getApuesta());
        existente.setUsuario(obj.getUsuario());
        existente.setEleccion(obj.getEleccion());
        existente.setMontoApostado(obj.getMontoApostado());
        existente.setGananciaObtenida(obj.getGananciaObtenida());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ParticipanteApuesta existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ParticipanteApuesta> listarPorApuesta(Long idApuesta, Pageable pageable) {
        return repository.findByApuesta_IdApuesta(idApuesta, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ParticipanteApuesta> listarPorUsuario(Long idUsuario, Pageable pageable) {
        return repository.findByUsuario_IdUsuario(idUsuario, pageable);
    }
}
