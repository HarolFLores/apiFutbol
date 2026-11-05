package com.example.apifutbol.service;

import com.example.apifutbol.entity.UsuarioRol;
import java.util.List;

public interface UsuarioRolService {
    List<UsuarioRol> listarRolesPorUsuario(Long idUsuario);
    UsuarioRol asignarRolAUsuario(UsuarioRol usuarioRol);
    void quitarRolAUsuario(Long idUsuario, Integer idRol);
}