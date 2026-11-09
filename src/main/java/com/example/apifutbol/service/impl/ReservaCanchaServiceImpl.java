package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.ReservaCancha;
import com.example.apifutbol.repository.ReservaCanchaRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.ReservaCanchaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservaCanchaServiceImpl implements ReservaCanchaService {

    @Autowired
    private ReservaCanchaRepository repository;

    @Autowired
    private CanchaRepository canchaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public ReservaCancha findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ReservaCancha no encontrado."));
    }

    @Transactional
    @Override
    public ReservaCancha create(ReservaCancha obj) {
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        if (obj.getUsuarioReserva() == null || obj.getUsuarioReserva().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioReserva.");
        }
        if (obj.getUsuarioReserva() != null) {
            obj.setUsuarioReserva(usuarioRepository.findById(obj.getUsuarioReserva().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioReserva con el ID indicado.")));
        }
        obj.setIdReserva(null);
        obj.setFechaCreacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public ReservaCancha update(Long id, ReservaCancha obj) {
        ReservaCancha existente = this.findById(id);
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        if (obj.getUsuarioReserva() == null || obj.getUsuarioReserva().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioReserva.");
        }
        if (obj.getUsuarioReserva() != null) {
            obj.setUsuarioReserva(usuarioRepository.findById(obj.getUsuarioReserva().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioReserva con el ID indicado.")));
        }
        existente.setCancha(obj.getCancha());
        existente.setUsuarioReserva(obj.getUsuarioReserva());
        existente.setFechaReserva(obj.getFechaReserva());
        existente.setHoraInicio(obj.getHoraInicio());
        existente.setHoraFin(obj.getHoraFin());
        existente.setMontoTotal(obj.getMontoTotal());
        existente.setMontoAdelanto(obj.getMontoAdelanto());
        existente.setEstadoReserva(obj.getEstadoReserva());
        existente.setCodigoQrAcceso(obj.getCodigoQrAcceso());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ReservaCancha existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> listarPorCancha(Long idCancha, Pageable pageable) {
        return repository.findByCancha_IdCancha(idCancha, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReservaCancha> listarPorUsuarioReserva(Long idUsuarioReserva, Pageable pageable) {
        return repository.findByUsuarioReserva_IdUsuario(idUsuarioReserva, pageable);
    }
}
