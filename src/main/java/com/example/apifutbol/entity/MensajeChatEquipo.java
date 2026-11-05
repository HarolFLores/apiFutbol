package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mensajesChatEquipo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MensajeChatEquipo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMensaje")
    private Long idMensaje;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idEquipo", nullable = false)
    private Equipo equipo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "idRemitente", nullable = false)
    private Usuario remitente;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipoMensaje", length = 30)
    private TipoMensaje tipoMensaje = TipoMensaje.TEXTO;

    @Column(name = "adjuntoUrl", length = 500)
    private String adjuntoUrl;

    @Column(name = "fechaEnvio")
    private LocalDateTime fechaEnvio = LocalDateTime.now();

    public enum TipoMensaje {
        TEXTO, IMAGEN, SISTEMA_ALINEACION
    }

}
