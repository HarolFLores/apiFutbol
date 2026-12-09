package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "notificaciones", indexes = @Index(name = "idx_notificaciones_usuario_leido", columnList = "id_usuario_destino, leido"))
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificacion")
    private Long idNotificacion;

    @ManyToOne
    @JoinColumn(name = "id_usuario_destino", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Usuario usuarioDestino;

    @Column(name = "titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "cuerpo", nullable = false, length = 500)
    private String cuerpo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_notificacion", nullable = false)
    private TipoNotificacion tipoNotificacion;

    @Column(name = "ruta_navegacion", length = 150)
    private String rutaNavegacion;

    @Builder.Default
    @Column(name = "leido")
    private Boolean leido = false;

    @Builder.Default
    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    public enum TipoNotificacion { RETO_RECIBIDO, RESERVA_CONFIRMADA, DESIGNACION_ARBITRAL, GOL_EN_VIVO, PAGO_RECIBIDO, INSCRIPCION_TORNEO, SISTEMA }
}
