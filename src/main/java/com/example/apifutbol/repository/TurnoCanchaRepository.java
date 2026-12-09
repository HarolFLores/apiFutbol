package com.example.apifutbol.repository;

import com.example.apifutbol.entity.TurnoCancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TurnoCanchaRepository extends JpaRepository<TurnoCancha, Long> {
    Page<TurnoCancha> findByCancha_IdCancha(Long idCancha, Pageable pageable);
    java.util.List<TurnoCancha> findByCancha_IdCanchaAndDiaSemanaAndDisponibleTrue(Long idCancha, Byte diaSemana);
    void deleteByCancha_IdCancha(Long idCancha);
}
