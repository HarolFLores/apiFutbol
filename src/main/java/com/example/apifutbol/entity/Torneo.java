package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.LinkedHashSet;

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

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "torneo_canchas",
            joinColumns = @JoinColumn(name = "id_torneo"),
            inverseJoinColumns = @JoinColumn(name = "id_cancha"))
    @Builder.Default
    private Set<Cancha> canchas = new LinkedHashSet<>();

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

    @Builder.Default
    @Column(name = "min_equipos", nullable = false)
    private Integer minEquipos = 2;

    @Builder.Default
    @Column(name = "participantes_por_equipo", nullable = false)
    private Integer participantesPorEquipo = 12;

    @Column(name = "costo_inscripcion", nullable = false, precision = 8, scale = 2)
    private BigDecimal costoInscripcion;

    @Builder.Default
    @Column(name = "medios_pago_inscripcion", length = 60)
    private String mediosPagoInscripcion = "EFECTIVO";

    @Column(name = "premio_campeon", length = 255)
    private String premioCampeon;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_limite_inscripcion", nullable = false)
    private LocalDateTime fechaLimiteInscripcion;

    @Column(name = "fecha_fin")
    private LocalDateTime fechaFin;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private Estado estado = Estado.INSCRIPCIONES_ABIERTAS;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_aprobacion", nullable = false, length = 20)
    private EstadoAprobacion estadoAprobacion = EstadoAprobacion.APROBADO;

    public enum EstadoAprobacion { PENDIENTE, APROBADO, RECHAZADO }

    public enum Modalidad { FUTBOL_5, FUTBOL_6, FUTBOL_7, FUTBOL_8, FUTBOL_11 }

    public enum Formato { LIGA, ELIMINATORIA, GRUPOS_Y_PLAYOFF }

    @OneToMany(mappedBy = "torneo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("idRecompensa ASC")
    @Builder.Default
    private List<TorneoRecompensa> recompensas = new ArrayList<>();

    public enum Estado { INSCRIPCIONES_ABIERTAS, INSCRIPCIONES_CERRADAS, EN_CURSO, FINALIZADO, CANCELADO }
}
