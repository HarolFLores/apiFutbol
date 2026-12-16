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
import com.example.apifutbol.entity.DesignacionArbitro;
import com.example.apifutbol.repository.DesignacionArbitroRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TransaccionPagoServiceImpl implements TransaccionPagoService {

    @Autowired
    private TransaccionPagoRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DesignacionArbitroRepository designacionArbitroRepository;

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

    @Transactional
    public TransaccionPago retirarHonorariosArbitro(Long arbitroId, BigDecimal monto, String metodoPago, String telefonoDestino) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa un monto mayor a S/ 0.00.");
        }
        var usuario = usuarioRepository.findById(arbitroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no válido."));

        BigDecimal totalLiberado = designacionArbitroRepository
                .findByArbitro_IdArbitro(arbitroId, Pageable.unpaged()).getContent().stream()
                .filter(d -> d.getEstadoAceptacion() == DesignacionArbitro.EstadoAceptacion.ACEPTADO
                        && d.getEstadoPagoHonorario() == DesignacionArbitro.EstadoPagoHonorario.LIBERADO_PAGADO)
                .map(d -> d.getMontoHonorario() == null ? BigDecimal.ZERO : d.getMontoHonorario())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRetirado = repository
                .findByUsuario_IdUsuario(arbitroId, Pageable.unpaged()).getContent().stream()
                .filter(t -> t.getConcepto() == TransaccionPago.Concepto.RETIRO_FONDOS
                        && t.getEstadoTransaccion() != TransaccionPago.EstadoTransaccion.RECHAZADO)
                .map(t -> t.getMonto() == null ? BigDecimal.ZERO : t.getMonto())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal disponible = totalLiberado.subtract(totalRetirado).max(BigDecimal.ZERO);
        if (monto.compareTo(disponible) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El monto supera tu saldo disponible (S/ " + disponible + ").");
        }

        TransaccionPago.MetodoPago metodo = TransaccionPago.MetodoPago.YAPE;
        if (metodoPago != null && metodoPago.trim().equalsIgnoreCase("PLIN")) {
            metodo = TransaccionPago.MetodoPago.PLIN;
        }

        return repository.save(TransaccionPago.builder()
                .usuario(usuario)
                .concepto(TransaccionPago.Concepto.RETIRO_FONDOS)
                .idReferencia(arbitroId)
                .monto(monto)
                .metodoPago(metodo)
                .codigoOperacionPasarela(telefonoDestino == null ? null : telefonoDestino.trim())
                .estadoTransaccion(TransaccionPago.EstadoTransaccion.APROBADO)
                .fechaTransaccion(LocalDateTime.now(ZoneId.of("America/Lima")))
                .build());
    }
}
