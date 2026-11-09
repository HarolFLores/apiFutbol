package com.example.apifutbol.repository;

import com.example.apifutbol.entity.VerificacionUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VerificacionUsuarioRepository extends JpaRepository<VerificacionUsuario, Long> {
    Optional<VerificacionUsuario> findFirstByUsuario_IdUsuarioAndPropositoAndUsadoEnIsNullOrderByFechaCreacionDesc(
            Long idUsuario, VerificacionUsuario.Proposito proposito);
    void deleteByUsuario_IdUsuario(Long idUsuario);
}
