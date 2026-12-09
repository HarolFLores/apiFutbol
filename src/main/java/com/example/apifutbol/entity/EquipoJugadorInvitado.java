package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "equipo_jugadores_invitados")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class EquipoJugadorInvitado {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_invitado")
    private Long idInvitado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_equipo", nullable = false)
    @JsonIgnore
    private Equipo equipo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 20)
    private String posicion;

    private Integer dorsal;

    @Column(name = "rating_estimado", nullable = false)
    @Builder.Default private Integer ratingEstimado = 70;

    @Column(nullable = false)
    @Builder.Default private Boolean titular = false;

    @Column(name = "coord_x", precision = 5, scale = 4)
    @Builder.Default private BigDecimal coordX = new BigDecimal("0.5000");

    @Column(name = "coord_y", precision = 5, scale = 4)
    @Builder.Default private BigDecimal coordY = new BigDecimal("0.5000");
}
