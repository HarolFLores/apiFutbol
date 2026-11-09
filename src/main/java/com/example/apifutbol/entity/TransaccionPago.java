package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "transacciones_pago")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class TransaccionPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_transaccion")
    private Long idTransaccion;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "concepto", nullable = false)
    private Concepto concepto;

    @Column(name = "id_referencia", nullable = false)
    private Long idReferencia;

    @Column(name = "monto", nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false)
    private MetodoPago metodoPago;

    @Column(name = "codigo_operacion_pasarela", length = 100)
    private String codigoOperacionPasarela;

    @Column(name = "comprobante_img_url", length = 500)
    private String comprobanteImgUrl;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_transaccion")
    private EstadoTransaccion estadoTransaccion = EstadoTransaccion.PENDIENTE;

    @Builder.Default
    @Column(name = "fecha_transaccion")
    private LocalDateTime fechaTransaccion = LocalDateTime.now();

    public enum Concepto { RESERVA_CANCHA, HONORARIO_ARBITRO, INSCRIPCION_TORNEO, ENTRADA_APUESTA, RETIRO_FONDOS }

    public enum MetodoPago { YAPE, PLIN, TARJETA, SALDO_BILLETERA_APP, EFECTIVO }

    public enum EstadoTransaccion { PENDIENTE, APROBADO, RECHAZADO, REEMBOLSADO }
}
