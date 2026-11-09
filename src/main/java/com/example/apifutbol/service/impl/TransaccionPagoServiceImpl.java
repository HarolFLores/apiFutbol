package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.TransaccionPago;
import com.example.apifutbol.repository.TransaccionPagoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.TransaccionPagoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransaccionPagoServiceImpl implements TransaccionPagoService {

    @Autowired
    private TransaccionPagoRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<TransaccionPago> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public TransaccionPago findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("TransaccionPago no encontrado."));
    }

    @Transactional
    @Override
    public TransaccionPago create(TransaccionPago obj) {
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        if (obj.getUsuario() != null) {
            obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        }
        obj.setIdTransaccion(null);
        obj.setFechaTransaccion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public TransaccionPago update(Long id, TransaccionPago obj) {
        TransaccionPago existente = this.findById(id);
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        if (obj.getUsuario() != null) {
            obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        }
        existente.setUsuario(obj.getUsuario());
        existente.setConcepto(obj.getConcepto());
        existente.setIdReferencia(obj.getIdReferencia());
        existente.setMonto(obj.getMonto());
        existente.setMetodoPago(obj.getMetodoPago());
        existente.setCodigoOperacionPasarela(obj.getCodigoOperacionPasarela());
        existente.setComprobanteImgUrl(obj.getComprobanteImgUrl());
        existente.setEstadoTransaccion(obj.getEstadoTransaccion());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        TransaccionPago existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<TransaccionPago> listarPorUsuario(Long idUsuario, Pageable pageable) {
        return repository.findByUsuario_IdUsuario(idUsuario, pageable);
    }
}
