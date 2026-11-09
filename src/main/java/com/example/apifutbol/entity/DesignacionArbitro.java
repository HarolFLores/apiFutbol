package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "designaciones_arbitro")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class DesignacionArbitro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_designacion")
    private Long idDesignacion;

    @ManyToOne
    @JoinColumn(name = "id_partido", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Partido partido;

    @ManyToOne
    @JoinColumn(name = "id_arbitro", nullable = false)
    private PerfilArbitro arbitro;

    @Column(name = "monto_honorario", nullable = false, precision = 8, scale = 2)
    private BigDecimal montoHonorario;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_aceptacion")
    private EstadoAceptacion estadoAceptacion = EstadoAceptacion.SOLICITADO;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago_honorario")
    private EstadoPagoHonorario estadoPagoHonorario = EstadoPagoHonorario.PENDIENTE;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    public enum EstadoAceptacion { SOLICITADO, ACEPTADO, RECHAZADO }

    public enum EstadoPagoHonorario { PENDIENTE, RETENIDO_APP, LIBERADO_PAGADO }
}
