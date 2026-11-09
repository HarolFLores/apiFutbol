package com.example.apifutbol.repository;

import com.example.apifutbol.entity.PerfilArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerfilArbitroRepository extends JpaRepository<PerfilArbitro, Long> {
    boolean existsByCodigoCodar(String codigoCodar);
    Page<PerfilArbitro> findByUsuario_IdUsuario(Long idArbitro, Pageable pageable);
}
