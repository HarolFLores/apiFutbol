package com.example.apifutbol.repository;

import com.example.apifutbol.entity.SesionUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface SesionUsuarioRepository extends JpaRepository<SesionUsuario, Long> {
    Optional<SesionUsuario> findByRefreshTokenHash(String refreshTokenHash);
    List<SesionUsuario> findByUsuario_IdUsuarioAndRevocadoEnIsNull(Long idUsuario);
}
