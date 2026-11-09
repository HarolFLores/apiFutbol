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
@Table(name = "eventos_partido")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class EventoPartido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento")
    private Long idEvento;

    @ManyToOne
    @JoinColumn(name = "id_partido", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Partido partido;

    @ManyToOne
    @JoinColumn(name = "id_equipo", nullable = false)
    private Equipo equipo;

    @ManyToOne
    @JoinColumn(name = "id_jugador_principal", nullable = false)
    private Usuario jugadorPrincipal;

    @ManyToOne
    @JoinColumn(name = "id_jugador_secundario", nullable = true)
    private Usuario jugadorSecundario;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false)
    private TipoEvento tipoEvento;

    @Column(name = "minuto", nullable = false)
    private Integer minuto;

    @Column(name = "observacion", length = 255)
    private String observacion;

    @Builder.Default
    @Column(name = "timestamp_evento")
    private LocalDateTime timestampEvento = LocalDateTime.now();

    public enum TipoEvento { GOL, GOL_PENAL, AUTOGOL, TARJETA_AMARILLA, TARJETA_ROJA, CAMBIO }
}
