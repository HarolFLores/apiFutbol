package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Partido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;

public interface PartidoRepository extends JpaRepository<Partido, Long> {
    Page<Partido> findByTipoAccesoAndEstadoPartidoNotIn(Partido.TipoAcceso acceso, List<Partido.EstadoPartido> estados, Pageable pageable);
    @Query("select p from Partido p where p.tipoAcceso = :acceso "
            + "and p.estadoPartido in :estados and (p.fechaPartido > :desde or (p.fechaPartido = :desde and p.horaPartido >= :horaDesde)) "
            + "and (p.reserva is null or p.reserva.estadoReserva = :reservaConfirmada) "
            + "order by p.fechaPartido asc, p.horaPartido asc")
    Page<Partido> findPublishedUpcoming(@Param("acceso") Partido.TipoAcceso acceso,
            @Param("desde") LocalDate desde, @Param("horaDesde") LocalTime horaDesde,
            @Param("estados") List<Partido.EstadoPartido> estados,
            @Param("reservaConfirmada") com.example.apifutbol.entity.ReservaCancha.EstadoReserva reservaConfirmada,
            Pageable pageable);
    @Query("select p from Partido p where (p.tipoAcceso = :publico and p.estadoPartido in :publicStates "
            + "and (p.fechaPartido > :desde or (p.fechaPartido = :desde and p.horaPartido >= :horaDesde)) "
            + "and (p.reserva is null or p.reserva.estadoReserva = :confirmada)) "
            + "or (p.tipoAcceso = :privado and p.creador.idUsuario = :creadorId and p.estadoPartido in :ownStates "
            + "and (p.fechaPartido > :desde or (p.fechaPartido = :desde and p.horaPartido >= :horaDesde)) "
            + "and (p.reserva is null or p.reserva.estadoReserva in :ownReservationStates)) "
            + "order by p.fechaPartido asc, p.horaPartido asc")
    Page<Partido> findVisibleUpcoming(@Param("publico") Partido.TipoAcceso publico,
            @Param("privado") Partido.TipoAcceso privado, @Param("creadorId") Long creadorId,
            @Param("desde") LocalDate desde, @Param("horaDesde") LocalTime horaDesde,
            @Param("publicStates") List<Partido.EstadoPartido> publicStates,
            @Param("ownStates") List<Partido.EstadoPartido> ownStates,
            @Param("confirmada") com.example.apifutbol.entity.ReservaCancha.EstadoReserva confirmada,
            @Param("ownReservationStates") List<com.example.apifutbol.entity.ReservaCancha.EstadoReserva> ownReservationStates,
            Pageable pageable);
    Page<Partido> findByEstadoPartidoNotIn(List<Partido.EstadoPartido> estados, Pageable pageable);
    boolean existsByCodigoAcceso(String codigoAcceso);
    @Query("select p from Partido p where p.estadoPartido = :estado and p.reserva.cancha.local.propietario.idUsuario = :ownerId")
    Page<Partido> findOwnerPending(@Param("ownerId") Long ownerId, @Param("estado") Partido.EstadoPartido estado, Pageable pageable);
    Page<Partido> findByCreador_IdUsuario(Long idCreador, Pageable pageable);
    Page<Partido> findByEquipoLocal_IdEquipo(Long idEquipoLocal, Pageable pageable);
    Page<Partido> findByEquipoVisitante_IdEquipo(Long idEquipoVisitante, Pageable pageable);
    Page<Partido> findByReserva_IdReserva(Long idReserva, Pageable pageable);
    java.util.Optional<Partido> findFirstByReserva_IdReserva(Long idReserva);
    Page<Partido> findByTorneo_IdTorneo(Long idTorneo, Pageable pageable);
    Page<Partido> findByArbitro_IdArbitro(Long idArbitro, Pageable pageable);
    Page<Partido> findByJugadorMvp_IdUsuario(Long idJugadorMvp, Pageable pageable);
    boolean existsByTorneo_IdTorneo(Long idTorneo);
}
