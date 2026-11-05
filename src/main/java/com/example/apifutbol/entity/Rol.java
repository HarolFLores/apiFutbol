package com.example.apifutbol.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rol {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRol")
    private Integer idRol;

    @Column(nullable = false, unique = true, length = 30)
    private String nombre;

    @Builder.Default
    @JsonIgnore
    @OneToMany(mappedBy = "rol")
    private Set<UsuarioRol> usuarioRoles = new HashSet<>();
}
