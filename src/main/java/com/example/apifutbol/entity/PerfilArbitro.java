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
@Table(name = "perfiles_arbitro")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class PerfilArbitro {

    @Id
    @Column(name = "id_arbitro")
    private Long idArbitro;

    @MapsId
    @OneToOne
    @JoinColumn(name = "id_arbitro", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Usuario usuario;

    @Column(name = "codigo_codar", unique = true, length = 50)
    private String codigoCodar;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "categoria_codar")
    private CategoriaCodar categoriaCodar = CategoriaCodar.AMATEUR;

    @Builder.Default
    @Column(name = "anios_experiencia")
    private Integer aniosExperiencia = 0;

    @Column(name = "tarifa_por_partido", nullable = false, precision = 8, scale = 2)
    private BigDecimal tarifaPorPartido;

    @Column(name = "certificado_codar_url", length = 500)
    private String certificadoCodarUrl;

    @Builder.Default
    @Column(name = "verificado_codar")
    private Boolean verificadoCodar = false;

    @Builder.Default
    @Column(name = "calificacion_promedio", precision = 3, scale = 2)
    private BigDecimal calificacionPromedio = new BigDecimal("5.00");

    @Builder.Default
    @Column(name = "partidos_arbitrados")
    private Integer partidosArbitrados = 0;

    public enum CategoriaCodar { PRIMERA, SEGUNDA, TERCERA, ASPIRANTE, AMATEUR }
}
