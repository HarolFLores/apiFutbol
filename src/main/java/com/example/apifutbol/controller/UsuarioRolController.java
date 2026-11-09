package com.example.apifutbol.controller;

import com.example.apifutbol.entity.UsuarioRol;
import com.example.apifutbol.service.impl.UsuarioRolServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuario-roles")
@CrossOrigin(origins = "*")
public class UsuarioRolController {

    @Autowired
    private UsuarioRolServiceImpl service;

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<UsuarioRol>> listarRolesPorUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(service.listarRolesPorUsuario(idUsuario));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<UsuarioRol> asignarRol(@RequestBody UsuarioRol usuarioRol) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.asignarRolAUsuario(usuarioRol));
    }

    @DeleteMapping("/usuario/{idUsuario}/rol/{idRol}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> quitarRol(@PathVariable Long idUsuario, @PathVariable Integer idRol) {
        service.quitarRolAUsuario(idUsuario, idRol);
        return ResponseEntity.noContent().build();
    }
}
