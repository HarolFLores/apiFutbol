package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.PerfilArbitro;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.PerfilArbitroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerfilArbitroServiceImpl implements PerfilArbitroService {

    @Autowired
    private PerfilArbitroRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<PerfilArbitro> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public PerfilArbitro findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("PerfilArbitro no encontrado."));
    }

    @Transactional
    @Override
    public PerfilArbitro create(PerfilArbitro obj) {
        if (obj.getUsuario() == null || obj.getUsuario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuario.");
        }
        if (obj.getUsuario() != null) {
            obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        }
        obj.setIdArbitro(obj.getUsuario().getIdUsuario());
        if (repository.existsById(obj.getIdArbitro())) {
            throw new IllegalArgumentException("El usuario ya tiene un perfil de árbitro.");
        }
        // @MapsId obtains the ID from usuario; a null ID selects persist.
        obj.setIdArbitro(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public PerfilArbitro update(Long id, PerfilArbitro obj) {
        PerfilArbitro existente = this.findById(id);
        existente.setCodigoCodar(obj.getCodigoCodar());
        existente.setCategoriaCodar(obj.getCategoriaCodar());
        existente.setAniosExperiencia(obj.getAniosExperiencia());
        existente.setTarifaPorPartido(obj.getTarifaPorPartido());
        existente.setCertificadoCodarUrl(obj.getCertificadoCodarUrl());
        existente.setVerificadoCodar(obj.getVerificadoCodar());
        existente.setCalificacionPromedio(obj.getCalificacionPromedio());
        existente.setPartidosArbitrados(obj.getPartidosArbitrados());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        PerfilArbitro existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<PerfilArbitro> listarPorUsuario(Long idArbitro, Pageable pageable) {
        return repository.findByUsuario_IdUsuario(idArbitro, pageable);
    }
}
