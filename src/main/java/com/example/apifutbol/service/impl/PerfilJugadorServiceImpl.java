package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.PerfilJugador;
import com.example.apifutbol.repository.PerfilJugadorRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.PerfilJugadorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerfilJugadorServiceImpl implements PerfilJugadorService {
    @Autowired
    private PerfilJugadorRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<PerfilJugador> findAllRanking(Pageable pageable) {
        return repository.findAllSortedByRanking(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public PerfilJugador findByIdUsuario(Long idUsuario) {
        return repository.findById(idUsuario)
                .orElseThrow(() -> new RuntimeException("Perfil de jugador no encontrado para el ID: " + idUsuario));
    }

    @Transactional
    @Override
    public PerfilJugador update(Long idUsuario, PerfilJugador obj) {
        PerfilJugador perfil = this.findByIdUsuario(idUsuario);
        perfil.setApodo(obj.getApodo());
        perfil.setPosicionPrincipal(obj.getPosicionPrincipal());
        perfil.setPiernaHabil(obj.getPiernaHabil());
        perfil.setAlturaCm(obj.getAlturaCm());
        perfil.setPesoKg(obj.getPesoKg());
        perfil.setFechaNacimiento(obj.getFechaNacimiento());
        return repository.save(perfil);
    }

    @Transactional
    @Override
    public PerfilJugador create(PerfilJugador obj) {
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        Long idUsuario = obj.getUsuario().getIdUsuario();
        if (repository.existsById(idUsuario)) {
            throw new IllegalArgumentException("El usuario ya tiene un perfil de jugador.");
        }
        obj.setUsuario(usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado.")));
        // @MapsId obtains the ID from the managed user when persisting.
        obj.setIdUsuario(null);
        obj.getUsuario().setPerfilJugador(obj);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public void delete(Long idUsuario) {
        PerfilJugador perfil = this.findByIdUsuario(idUsuario);
        perfil.getUsuario().setPerfilJugador(null);
        repository.delete(perfil);
    }
}
