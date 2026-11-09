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
@Table(name = "participantes_apuesta")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class ParticipanteApuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_participacion")
    private Long idParticipacion;

    @ManyToOne
    @JoinColumn(name = "id_apuesta", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private RetoApuesta apuesta;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "eleccion", nullable = false)
    private Eleccion eleccion;

    @Column(name = "monto_apostado", nullable = false, precision = 8, scale = 2)
    private BigDecimal montoApostado;

    @Builder.Default
    @Column(name = "ganancia_obtenida", precision = 10, scale = 2)
    private BigDecimal gananciaObtenida = new BigDecimal("0.00");

    @Builder.Default
    @Column(name = "fecha_participacion")
    private LocalDateTime fechaParticipacion = LocalDateTime.now();

    public enum Eleccion { LOCAL, EMPATE, VISITANTE }
}
