package com.example.apifutbol.service;

import com.example.apifutbol.entity.PerfilArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PerfilArbitroService {
    Page<PerfilArbitro> findAll(Pageable pageable);
    PerfilArbitro findById(Long id);
    PerfilArbitro create(PerfilArbitro obj);
    PerfilArbitro update(Long id, PerfilArbitro obj);
    void delete(Long id);
    Page<PerfilArbitro> listarPorUsuario(Long idArbitro, Pageable pageable);
}
