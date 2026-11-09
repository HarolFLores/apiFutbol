package com.example.apifutbol.service;

import com.example.apifutbol.entity.TransaccionPago;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TransaccionPagoService {
    Page<TransaccionPago> findAll(Pageable pageable);
    TransaccionPago findById(Long id);
    TransaccionPago create(TransaccionPago obj);
    TransaccionPago update(Long id, TransaccionPago obj);
    void delete(Long id);
    Page<TransaccionPago> listarPorUsuario(Long idUsuario, Pageable pageable);
}
