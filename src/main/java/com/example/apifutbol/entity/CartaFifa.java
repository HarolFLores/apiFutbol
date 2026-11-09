package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Check(constraints = "media_ovr between 1 and 99 and ritmo_pac between 1 and 99 and tiro_sho between 1 and 99 and pase_pas between 1 and 99 and regate_dri between 1 and 99 and defensa_def between 1 and 99 and fisico_phy between 1 and 99")
@Table(name = "cartas_fifa")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class CartaFifa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_carta")
    private Long idCarta;

    @OneToOne
    @JoinColumn(name = "id_usuario", nullable = false, unique = true)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Usuario usuario;

    @Column(name = "media_ovr", nullable = false)
    @Builder.Default
    private Integer mediaOvr = 60;

    @Column(name = "ritmo_pac", nullable = false)
    @Builder.Default
    private Integer ritmoPac = 60;

    @Column(name = "tiro_sho", nullable = false)
    @Builder.Default
    private Integer tiroSho = 60;

    @Column(name = "pase_pas", nullable = false)
    @Builder.Default
    private Integer pasePas = 60;

    @Column(name = "regate_dri", nullable = false)
    @Builder.Default
    private Integer regateDri = 60;

    @Column(name = "defensa_def", nullable = false)
    @Builder.Default
    private Integer defensaDef = 60;

    @Column(name = "fisico_phy", nullable = false)
    @Builder.Default
    private Integer fisicoPhy = 60;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_carta")
    @Builder.Default
    private TipoCarta tipoCarta = TipoCarta.BRONCE;

    @Column(name = "ultima_actualizacion")
    @Builder.Default
    private LocalDateTime ultimaActualizacion = LocalDateTime.now();

    public enum TipoCarta { BRONCE, PLATA, ORO, IF_TOTW, LEYENDA }
}
