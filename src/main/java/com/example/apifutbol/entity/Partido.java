package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "partidos", indexes = @Index(name = "idx_partidos_estado_fecha", columnList = "estado_partido, fecha_partido"))
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Partido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_partido")
    private Long idPartido;

    @ManyToOne
    @JoinColumn(name = "id_creador", nullable = false)
    private Usuario creador;

    @ManyToOne
    @JoinColumn(name = "id_equipo_local", nullable = true)
    private Equipo equipoLocal;

    @ManyToOne
    @JoinColumn(name = "id_equipo_visitante", nullable = true)
    private Equipo equipoVisitante;

    @ManyToOne
    @JoinColumn(name = "id_reserva", nullable = true)
    private ReservaCancha reserva;

    @ManyToOne
    @JoinColumn(name = "id_torneo", nullable = true)
    private Torneo torneo;

    @ManyToOne
    @JoinColumn(name = "id_arbitro", nullable = true)
    private PerfilArbitro arbitro;

    @Column(name = "nombre_partido", length = 120)
    private String nombrePartido;

    @Column(name = "formato", length = 20)
    private String formato;

    @Column(name = "duracion_horas")
    private Integer duracionHoras;

    @Column(name = "costo_por_jugador", precision = 8, scale = 2)
    private java.math.BigDecimal costoPorJugador;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_apuesta", length = 30)
    private ModalidadApuesta modalidadApuesta = ModalidadApuesta.SOLO_CANCHA;

    @Column(name = "monto_apuesta", precision = 8, scale = 2)
    private java.math.BigDecimal montoApuesta;

    @Column(name = "nota_apuesta", length = 250)
    private String notaApuesta;


    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_acceso", length = 15)
    private TipoAcceso tipoAcceso = TipoAcceso.PUBLICO;

    @Column(name = "codigo_acceso", length = 6, unique = true)
    private String codigoAcceso;

    @Column(name = "mensaje_estado", length = 1000)
    private String mensajeEstado;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_partido")
    private TipoPartido tipoPartido = TipoPartido.AMISTOSO;

    @Column(name = "fecha_partido", nullable = false)
    private LocalDate fechaPartido;

    @Column(name = "hora_partido", nullable = false)
    private LocalTime horaPartido;

    @Builder.Default
    @Column(name = "goles_local")
    private Integer golesLocal = 0;

    @Builder.Default
    @Column(name = "goles_visitante")
    private Integer golesVisitante = 0;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_partido")
    private EstadoPartido estadoPartido = EstadoPartido.BUSCANDO_RIVAL;

    @ManyToOne
    @JoinColumn(name = "id_jugador_mvp", nullable = true)
    private Usuario jugadorMvp;

    @Builder.Default
    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public enum TipoPartido { AMISTOSO, RETO_APUESTA, TORNEO }
    public enum TipoAcceso { PUBLICO, PRIVADO }
    public enum ModalidadApuesta {
        SOLO_CANCHA,
        PERDEDOR_PAGA_CANCHA,
        APUESTA_POR_PERSONA,
        APUESTA_POR_EQUIPO
    }

    public enum EstadoPartido { PENDIENTE_APROBACION, REPROGRAMACION_REQUERIDA, BUSCANDO_RIVAL, PROGRAMADO, EN_VIVO_1T, ENTRETIEMPO, EN_VIVO_2T, FINALIZADO, SUSPENDIDO, CANCELADO }
}
