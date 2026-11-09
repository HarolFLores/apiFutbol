package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "actas_partido")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class ActaPartido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_acta")
    private Long idActa;

    @ManyToOne
    @JoinColumn(name = "id_partido", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Partido partido;

    @ManyToOne
    @JoinColumn(name = "id_arbitro", nullable = false)
    private PerfilArbitro arbitro;

    @Column(name = "goles_local_oficial", nullable = false)
    private Integer golesLocalOficial;

    @Column(name = "goles_visitante_oficial", nullable = false)
    private Integer golesVisitanteOficial;

    @Column(name = "incidencias", columnDefinition = "TEXT")
    private String incidencias;

    @ManyToOne
    @JoinColumn(name = "walkover_equipo_id", nullable = true)
    private Equipo walkoverEquipo;

    @Builder.Default
    @Column(name = "firmado_capitan_local")
    private Boolean firmadoCapitanLocal = false;

    @Builder.Default
    @Column(name = "firmado_capitan_visitante")
    private Boolean firmadoCapitanVisitante = false;

    @Builder.Default
    @Column(name = "fecha_emision")
    private LocalDateTime fechaEmision = LocalDateTime.now();
}
