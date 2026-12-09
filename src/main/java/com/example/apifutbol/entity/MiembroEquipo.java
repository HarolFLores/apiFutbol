package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "miembros_equipo", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"id_equipo", "id_usuario"})
})
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class MiembroEquipo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_miembro")
    private Long idMiembro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_equipo", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Equipo equipo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_en_equipo", length = 20)
    @Builder.Default
    private RolEnEquipo rolEnEquipo = RolEnEquipo.TITULAR;

    private Integer dorsal;

    @Column(name = "coord_x", precision = 5, scale = 4)
    @Builder.Default
    private BigDecimal coordX = new BigDecimal("0.5000");

    @Column(name = "coord_y", precision = 5, scale = 4)
    @Builder.Default
    private BigDecimal coordY = new BigDecimal("0.5000");

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_membresia", length = 20)
    @Builder.Default
    private EstadoMembresia estadoMembresia = EstadoMembresia.ACTIVO;

    @Column(name = "origen_membresia", length = 20, nullable = false)
    @Builder.Default
    private String origenMembresia = "SOLICITUD";

    @Column(name = "fecha_ingreso")
    @Builder.Default
    private LocalDateTime fechaIngreso = LocalDateTime.now();

    public enum RolEnEquipo { CAPITAN, SUBCAPITAN, TITULAR, SUPLENTE }
    public enum EstadoMembresia { PENDIENTE, ACTIVO, INACTIVO }
}
