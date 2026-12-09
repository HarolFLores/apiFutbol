package com.example.apifutbol.repository;

import com.example.apifutbol.entity.ReservaCancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public interface ReservaCanchaRepository extends JpaRepository<ReservaCancha, Long> {
    Page<ReservaCancha> findByCancha_IdCancha(Long idCancha, Pageable pageable);
    Page<ReservaCancha> findByUsuarioReserva_IdUsuario(Long idUsuarioReserva, Pageable pageable);
    List<ReservaCancha> findByEstadoReservaAndFechaLimitePagoLessThanEqual(
            ReservaCancha.EstadoReserva estado, LocalDateTime deadline);
    List<ReservaCancha> findByCancha_IdCanchaAndFechaReservaAndEstadoReservaNot(
            Long idCancha, LocalDate date, ReservaCancha.EstadoReserva status);
    boolean existsByCancha_IdCanchaAndFechaReservaAndHoraInicio(
            Long idCancha, LocalDate fechaReserva, LocalTime horaInicio);
}
