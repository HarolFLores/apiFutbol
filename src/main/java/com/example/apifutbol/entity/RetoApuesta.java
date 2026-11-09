package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "retos_apuestas")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class RetoApuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_apuesta")
    private Long idApuesta;

    @ManyToOne
    @JoinColumn(name = "id_partido", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Partido partido;

    @ManyToOne
    @JoinColumn(name = "id_creador", nullable = false)
    private Usuario creador;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_apuesta", nullable = false)
    private ModalidadApuesta modalidadApuesta;

    @Column(name = "monto_entrada", nullable = false, precision = 8, scale = 2)
    private BigDecimal montoEntrada;

    @Builder.Default
    @Column(name = "pozo_total_acumulado", precision = 10, scale = 2)
    private BigDecimal pozoTotalAcumulado = new BigDecimal("0.00");

    @Builder.Default
    @Column(name = "comision_plataforma", precision = 5, scale = 2)
    private BigDecimal comisionPlataforma = new BigDecimal("5.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "pronostico_ganador")
    private PronosticoGanador pronosticoGanador;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_apuesta")
    private EstadoApuesta estadoApuesta = EstadoApuesta.ABIERTA;

    @Builder.Default
    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public enum ModalidadApuesta { POZO_EQUIPO_VS_EQUIPO, EL_PERDEDOR_PAGA_CANCHA, APUESTA_PUBLICA }

    public enum PronosticoGanador { LOCAL, EMPATE, VISITANTE }

    public enum EstadoApuesta { ABIERTA, BLOQUEADA_EN_JUEGO, LIQUIDADA, ANULADA }
}
