package com.example.apifutbol.repository;

import com.example.apifutbol.entity.LocalDeportivo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalDeportivoRepository extends JpaRepository<LocalDeportivo, Long> {
    boolean existsByRuc(String ruc);
    Page<LocalDeportivo> findByPropietario_IdUsuario(Long idPropietario, Pageable pageable);
    java.util.Optional<LocalDeportivo> findFirstByPropietario_IdUsuarioOrderByIdLocalAsc(Long idPropietario);
    java.util.Optional<LocalDeportivo> findFirstByPropietario_IdUsuarioAndEstadoOrderByIdLocalAsc(Long idPropietario, LocalDeportivo.Estado estado);
    Page<LocalDeportivo> findByEstadoAndPropietario_EmailVerificado(LocalDeportivo.Estado estado, Boolean emailVerificado, Pageable pageable);
}
