package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.RetoApuesta;
import com.example.apifutbol.repository.RetoApuestaRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.RetoApuestaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RetoApuestaServiceImpl implements RetoApuestaService {

    @Autowired
    private RetoApuestaRepository repository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<RetoApuesta> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public RetoApuesta findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("RetoApuesta no encontrado."));
    }

    @Transactional
    @Override
    public RetoApuesta create(RetoApuesta obj) {
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getCreador() == null || obj.getCreador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar creador.");
        }
        if (obj.getCreador() != null) {
            obj.setCreador(usuarioRepository.findById(obj.getCreador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe creador con el ID indicado.")));
        }
        obj.setIdApuesta(null);
        obj.setFechaCreacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public RetoApuesta update(Long id, RetoApuesta obj) {
        RetoApuesta existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getCreador() == null || obj.getCreador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar creador.");
        }
        if (obj.getCreador() != null) {
            obj.setCreador(usuarioRepository.findById(obj.getCreador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe creador con el ID indicado.")));
        }
        existente.setPartido(obj.getPartido());
        existente.setCreador(obj.getCreador());
        existente.setModalidadApuesta(obj.getModalidadApuesta());
        existente.setMontoEntrada(obj.getMontoEntrada());
        existente.setPozoTotalAcumulado(obj.getPozoTotalAcumulado());
        existente.setComisionPlataforma(obj.getComisionPlataforma());
        existente.setPronosticoGanador(obj.getPronosticoGanador());
        existente.setEstadoApuesta(obj.getEstadoApuesta());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        RetoApuesta existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<RetoApuesta> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<RetoApuesta> listarPorCreador(Long idCreador, Pageable pageable) {
        return repository.findByCreador_IdUsuario(idCreador, pageable);
    }
}
