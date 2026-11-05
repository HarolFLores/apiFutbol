package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.UsuarioRol;
import com.example.apifutbol.repository.UsuarioRolRepository;
import com.example.apifutbol.service.UsuarioRolService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UsuarioRolServiceImpl implements UsuarioRolService {

    @Autowired
    private UsuarioRolRepository repository;

    @Transactional(readOnly = true)
    @Override
    public List<UsuarioRol> listarRolesPorUsuario(Long idUsuario) {
        return repository.findByUsuario_IdUsuario(idUsuario);
    }

    @Transactional
    @Override
    public UsuarioRol asignarRolAUsuario(UsuarioRol usuarioRol) {
        if (usuarioRol.getUsuario() != null && usuarioRol.getRol() != null) {
            UsuarioRol.UsuarioRolId id = new UsuarioRol.UsuarioRolId(
                    usuarioRol.getUsuario().getIdUsuario(),
                    usuarioRol.getRol().getIdRol()
            );
            usuarioRol.setId(id);
        }
        usuarioRol.setFechaAsignacion(LocalDateTime.now());
        return repository.save(usuarioRol);
    }

    @Transactional
    @Override
    public void quitarRolAUsuario(Long idUsuario, Integer idRol) {
        UsuarioRol.UsuarioRolId id = new UsuarioRol.UsuarioRolId(idUsuario, idRol);
        if (repository.existsById(id)) {
            repository.deleteById(id);
        } else {
            throw new RuntimeException("La relación usuario-rol no existe.");
        }
    }
}