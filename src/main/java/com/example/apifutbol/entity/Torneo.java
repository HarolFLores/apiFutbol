package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "torneos")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Torneo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_torneo")
    private Long idTorneo;

    @ManyToOne
    @JoinColumn(name = "id_local", nullable = false)
    private LocalDeportivo local;

    @ManyToOne
    @JoinColumn(name = "id_organizador", nullable = false)
    private Usuario organizador;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad", nullable = false)
    private Modalidad modalidad;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "formato")
    private Formato formato = Formato.GRUPOS_Y_PLAYOFF;

    @Column(name = "max_equipos", nullable = false)
    private Integer maxEquipos;

    @Column(name = "costo_inscripcion", nullable = false, precision = 8, scale = 2)
    private BigDecimal costoInscripcion;

    @Column(name = "premio_campeon", length = 255)
    private String premioCampeon;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private Estado estado = Estado.INSCRIPCIONES_ABIERTAS;

    public enum Modalidad { FUTBOL_5, FUTBOL_6, FUTBOL_7, FUTBOL_8, FUTBOL_11 }

    public enum Formato { LIGA, ELIMINATORIA, GRUPOS_Y_PLAYOFF }

    public enum Estado { INSCRIPCIONES_ABIERTAS, EN_CURSO, FINALIZADO, CANCELADO }
}
