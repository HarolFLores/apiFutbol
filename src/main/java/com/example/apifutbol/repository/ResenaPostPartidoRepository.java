package com.example.apifutbol.repository;

import com.example.apifutbol.entity.ResenaPostPartido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResenaPostPartidoRepository extends JpaRepository<ResenaPostPartido, Long> {
    Page<ResenaPostPartido> findByPartido_IdPartido(Long idPartido, Pageable pageable);
    Page<ResenaPostPartido> findByEvaluador_IdUsuario(Long idEvaluador, Pageable pageable);
    Page<ResenaPostPartido> findByArbitroEvaluado_IdArbitro(Long idArbitroEvaluado, Pageable pageable);
    Page<ResenaPostPartido> findByCanchaEvaluada_IdCancha(Long idCanchaEvaluada, Pageable pageable);
    Page<ResenaPostPartido> findByEquipoRivalEvaluado_IdEquipo(Long idEquipoRivalEvaluado, Pageable pageable);
}
