package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_reto_partido", uniqueConstraints =
        @UniqueConstraint(name = "uk_reto_partido_equipo", columnNames = {"id_partido", "id_equipo_reto"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class SolicitudRetoPartido {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud_reto")
    private Long idSolicitudReto;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_partido", nullable = false)
    private Partido partido;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_equipo_reto", nullable = false)
    private Equipo equipoRetador;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_capitan_solicitante", nullable = false)
    private Usuario capitanSolicitante;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 15)
    private Estado estado = Estado.PENDIENTE;

    @Builder.Default
    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud = LocalDateTime.now();

    @Column(name = "fecha_decision")
    private LocalDateTime fechaDecision;

    public enum Estado { PENDIENTE, ACEPTADO, RECHAZADO }
}
