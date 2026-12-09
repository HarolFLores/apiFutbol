package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "reservas_cancha", uniqueConstraints = @UniqueConstraint(name = "uk_cancha_horario", columnNames = {"id_cancha", "fecha_reserva", "hora_inicio"}), indexes = @Index(name = "idx_reservas_fecha_estado", columnList = "fecha_reserva, estado_reserva"))
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class ReservaCancha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long idReserva;

    @ManyToOne
    @JoinColumn(name = "id_cancha", nullable = false)
    private Cancha cancha;

    @ManyToOne
    @JoinColumn(name = "id_usuario_reserva")
    private Usuario usuarioReserva;

    @Column(name = "nombre_contacto", length = 120)
    private String nombreContacto;

    @Column(name = "email_contacto", length = 150)
    private String emailContacto;

    @Column(name = "telefono_contacto", length = 30)
    private String telefonoContacto;

    @Column(name = "fecha_reserva", nullable = false)
    private LocalDate fechaReserva;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "monto_total", nullable = false, precision = 8, scale = 2)
    private BigDecimal montoTotal;

    @Builder.Default
    @Column(name = "monto_adelanto", precision = 8, scale = 2)
    private BigDecimal montoAdelanto = new BigDecimal("0.00");

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", length = 20)
    private MetodoPago metodoPago = MetodoPago.EFECTIVO;

    @Column(name = "fecha_limite_pago")
    private LocalDateTime fechaLimitePago;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_reserva")
    private EstadoReserva estadoReserva = EstadoReserva.PENDIENTE_PAGO;

    @Column(name = "codigo_qr_acceso", unique = true, length = 100)
    private String codigoQrAcceso;

    @Builder.Default
    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public enum MetodoPago { EFECTIVO, YAPE, PLIN }
    public enum EstadoReserva { PENDIENTE_APROBACION, PENDIENTE_PAGO, CONFIRMADA, EN_CURSO, COMPLETADA, CANCELADA }
}
