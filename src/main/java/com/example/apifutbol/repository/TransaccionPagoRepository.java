package com.example.apifutbol.repository;

import com.example.apifutbol.entity.TransaccionPago;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaccionPagoRepository extends JpaRepository<TransaccionPago, Long> {
    Page<TransaccionPago> findByUsuario_IdUsuario(Long idUsuario, Pageable pageable);
}
