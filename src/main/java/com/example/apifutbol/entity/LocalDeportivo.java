package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "locales_deportivos")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class LocalDeportivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_local")
    private Long idLocal;

    @ManyToOne
    @JoinColumn(name = "id_propietario", nullable = false)
    private Usuario propietario;

    @Column(name = "nombre_comercial", nullable = false, length = 150)
    private String nombreComercial;

    @Column(name = "ruc", length = 15)
    private String ruc;

    @Column(name = "direccion", nullable = false, length = 255)
    private String direccion;

    @Column(name = "latitud", precision = 10, scale = 8)
    private BigDecimal latitud;

    @Column(name = "longitud", precision = 11, scale = 8)
    private BigDecimal longitud;

    @Column(name = "telefono_contacto", length = 20)
    private String telefonoContacto;

    @Builder.Default
    @Column(name = "tiene_estacionamiento")
    private Boolean tieneEstacionamiento = false;

    @Builder.Default
    @Column(name = "tiene_duchas")
    private Boolean tieneDuchas = false;

    @Builder.Default
    @Column(name = "tiene_kiosco")
    private Boolean tieneKiosco = true;

    @Column(name = "foto_portada_url", length = 500)
    private String fotoPortadaUrl;

    @Builder.Default
    @Column(name = "calificacion_promedio", precision = 3, scale = 2)
    private BigDecimal calificacionPromedio = new BigDecimal("5.00");

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private Estado estado = Estado.ACTIVO;

    public enum Estado { ACTIVO, MANTENIMIENTO, INACTIVO }
}
