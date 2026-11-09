package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.io.Serializable;
import java.util.Objects;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "tabla_posiciones_torneo")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class TablaPosicionTorneo {

    @EmbeddedId
    @Builder.Default
    private TablaPosicionTorneoId id = new TablaPosicionTorneoId();

    @MapsId("idTorneo")
    @ManyToOne
    @JoinColumn(name = "id_torneo", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Torneo torneo;

    @MapsId("idEquipo")
    @ManyToOne
    @JoinColumn(name = "id_equipo", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Equipo equipo;

    @Builder.Default
    @Column(name = "partidos_jugados")
    private Integer partidosJugados = 0;

    @Builder.Default
    @Column(name = "ganados")
    private Integer ganados = 0;

    @Builder.Default
    @Column(name = "empatados")
    private Integer empatados = 0;

    @Builder.Default
    @Column(name = "perdidos")
    private Integer perdidos = 0;

    @Builder.Default
    @Column(name = "goles_favor")
    private Integer golesFavor = 0;

    @Builder.Default
    @Column(name = "goles_contra")
    private Integer golesContra = 0;

    @Column(name = "diferencia_goles", insertable = false, updatable = false, columnDefinition = "int generated always as (goles_favor - goles_contra) stored")
    private Integer diferenciaGoles;

    @Builder.Default
    @Column(name = "puntos")
    private Integer puntos = 0;

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor(onConstructor_ = @JsonCreator)
    @AllArgsConstructor
    public static class TablaPosicionTorneoId implements Serializable {
        @Column(name = "id_torneo")
        private Long idTorneo;

        @Column(name = "id_equipo")
        private Long idEquipo;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            TablaPosicionTorneoId that = (TablaPosicionTorneoId) o;
            return Objects.equals(idTorneo, that.idTorneo) && Objects.equals(idEquipo, that.idEquipo);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idTorneo, idEquipo);
        }
    }
}
