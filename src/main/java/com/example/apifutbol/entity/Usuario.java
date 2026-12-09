package com.example.apifutbol.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor(onConstructor_ = @JsonCreator)
@AllArgsConstructor
@Builder
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long idUsuario;

    @Column(length = 100, nullable = false)
    private String nombres;

    @Column(length = 100, nullable = false)
    private String apellidos;

    @Column(length = 15, unique = true)
    private String dni;

    @Column(length = 20)
    private String telefono;

    @Column(length = 120, unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String passwordHash;

    @Column(name = "email_verificado", nullable = false)
    @Builder.Default
    private Boolean emailVerificado = false;

    @Column(name = "failed_login_attempts", nullable = false)
    @Builder.Default
    private Integer failedLoginAttempts = 0;

    @Column(name = "login_locked_until")
    private LocalDateTime loginLockedUntil;

    @Column(name = "foto_perfil_url", length = 500)
    private String fotoPerfil;

    // Team and match responses serialize Usuario directly. The Android client
    // consumes these compatibility properties as UserResponse.nombre/foto.
    @JsonProperty(value = "nombre", access = JsonProperty.Access.READ_ONLY)
    public String getNombre() {
        String nombresCompletos = nombres == null ? "" : nombres.trim();
        String apellidosCompletos = apellidos == null ? "" : apellidos.trim();
        return (nombresCompletos + " " + apellidosCompletos).trim();
    }

    @JsonProperty(value = "foto", access = JsonProperty.Access.READ_ONLY)
    public String getFoto() {
        return fotoPerfil;
    }

    @JsonProperty(value = "roles", access = JsonProperty.Access.READ_ONLY)
    public List<String> getRoles() {
        if (usuarioRoles == null) return List.of();
        return usuarioRoles.stream()
                .map(UsuarioRol::getRol)
                .filter(java.util.Objects::nonNull)
                .map(Rol::getNombre)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    @Column(name = "token_recuperacion", length = 255)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String tokenRecuperacion;

    @Column(name = "expiracion_token")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private LocalDateTime expiracionToken;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    @Builder.Default
    private EstadoUsuario estado = EstadoUsuario.ACTIVO;

    @Column(name = "fecha_registro")
    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @Builder.Default
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<UsuarioRol> usuarioRoles = new HashSet<>();

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL)
    private PerfilJugador perfilJugador;

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL)
    private CartaFifa cartaFifa;

    public enum EstadoUsuario {ACTIVO, SUSPENDIDO, ELIMINADO}
}
