package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "equipos")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Equipo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEquipo;

    @Column(length = 100, nullable = false)
    private String nombre;

    @Column(length = 5)
    private String abreviatura;

    @Column(name = "escudo_url", length = 500)
    private String escudoUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_capitan", nullable = false)
    private Usuario capitan;

    @Column(name = "formacion_predeterminada", length = 20)
    @Builder.Default
    private String formacionPredeterminada = "1-2-2-1";

    @Column(name = "puntos_ranking_equipo")
    @Builder.Default
    private Integer puntosRankingEquipo = 1000;

    @Column(name = "partidos_ganados")
    @Builder.Default
    private Integer partidosGanados = 0;

    @Column(name = "partidos_empatados")
    @Builder.Default
    private Integer partidosEmpatados = 0;

    @Column(name = "partidos_perdidos")
    @Builder.Default
    private Integer partidosPerdidos = 0;

    @Column(name = "fecha_creacion")
    @Builder.Default
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @OneToMany(mappedBy = "equipo", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<MiembroEquipo> miembros = new HashSet<>();
}
