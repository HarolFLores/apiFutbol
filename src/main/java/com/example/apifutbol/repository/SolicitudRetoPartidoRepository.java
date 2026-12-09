package com.example.apifutbol.repository;

import com.example.apifutbol.entity.SolicitudRetoPartido;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SolicitudRetoPartidoRepository extends JpaRepository<SolicitudRetoPartido, Long> {
    List<SolicitudRetoPartido> findByPartido_IdPartidoAndEstadoOrderByFechaSolicitudAsc(
            Long idPartido, SolicitudRetoPartido.Estado estado);
    Optional<SolicitudRetoPartido> findByPartido_IdPartidoAndEquipoRetador_IdEquipo(Long idPartido, Long idEquipo);
    Optional<SolicitudRetoPartido> findByIdSolicitudRetoAndPartido_IdPartido(Long idSolicitud, Long idPartido);
}
