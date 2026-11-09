package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.Check;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "resenas_post_partido")
@Check(constraints = "puntuacion between 1 and 5")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class ResenaPostPartido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resena")
    private Long idResena;

    @ManyToOne
    @JoinColumn(name = "id_partido", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Partido partido;

    @ManyToOne
    @JoinColumn(name = "id_evaluador", nullable = false)
    private Usuario evaluador;

    @ManyToOne
    @JoinColumn(name = "id_arbitro_evaluado", nullable = true)
    private PerfilArbitro arbitroEvaluado;

    @ManyToOne
    @JoinColumn(name = "id_cancha_evaluada", nullable = true)
    private Cancha canchaEvaluada;

    @ManyToOne
    @JoinColumn(name = "id_equipo_rival_evaluado", nullable = true)
    private Equipo equipoRivalEvaluado;

    @Column(name = "puntuacion", nullable = false)
    private Byte puntuacion;

    @Column(name = "comentario", length = 500)
    private String comentario;

    @Builder.Default
    @Column(name = "fecha_resena")
    private LocalDateTime fechaResena = LocalDateTime.now();
}
