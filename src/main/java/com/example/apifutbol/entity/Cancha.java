package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "canchas")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Cancha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cancha")
    private Long idCancha;

    @ManyToOne
    @JoinColumn(name = "id_local", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LocalDeportivo local;

    @Column(name = "nombre_cancha", nullable = false, length = 80)
    private String nombreCancha;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad", nullable = false)
    private Modalidad modalidad;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_superficie")
    private TipoSuperficie tipoSuperficie = TipoSuperficie.SINTETICO;

    @Builder.Default
    @Column(name = "techada")
    private Boolean techada = false;

    @Column(name = "precio_base_hora", nullable = false, precision = 8, scale = 2)
    private BigDecimal precioBaseHora;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private Estado estado = Estado.DISPONIBLE;

    public enum Modalidad { FUTBOL_5, FUTBOL_6, FUTBOL_7, FUTBOL_8, FUTBOL_11 }

    public enum TipoSuperficie { SINTETICO, GRASS_NATURAL, LOZA_CEMENTO }

    public enum Estado { DISPONIBLE, MANTENIMIENTO, INACTIVA }
}
