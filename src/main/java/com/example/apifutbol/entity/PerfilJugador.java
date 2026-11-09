package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "perfiles_jugador")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class PerfilJugador {
    @Id
    @Column(name = "id_usuario")
    private Long idUsuario;

    @OneToOne
    @MapsId
    @JoinColumn(name = "id_usuario")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Usuario usuario;

    @Column(length = 50)
    private String apodo;

    @Enumerated(EnumType.STRING)
    @Column(name = "posicion_principal", nullable = false, length = 10)
    private PosicionPrincipal posicionPrincipal;

    @Enumerated(EnumType.STRING)
    @Column(name = "pierna_habil", length = 20)
    @Builder.Default
    private PiernaHabil piernaHabil = PiernaHabil.DERECHA;

    @Column(name = "altura_cm")
    private Integer alturaCm;

    @Column(name = "peso_kg", precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "partidos_jugados")
    @Builder.Default
    private Integer partidosJugados = 0;

    @Column(name = "goles_totales")
    @Builder.Default
    private Integer golesTotales = 0;

    @Column(name = "asistencias_totales")
    @Builder.Default
    private Integer asistenciasTotales = 0;

    @Column(name = "mvp_ganados")
    @Builder.Default
    private Integer mvpGanados = 0;

    @Column(name = "puntos_ranking")
    @Builder.Default
    private Integer puntosRanking = 1000;

    public enum PosicionPrincipal { POR, DEF, MC, DEL }
    public enum PiernaHabil { DERECHA, IZQUIERDA, AMBIDIESTRO }
}
