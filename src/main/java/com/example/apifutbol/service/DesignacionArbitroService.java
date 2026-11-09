package com.example.apifutbol.service;

import com.example.apifutbol.entity.DesignacionArbitro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DesignacionArbitroService {
    Page<DesignacionArbitro> findAll(Pageable pageable);
    DesignacionArbitro findById(Long id);
    DesignacionArbitro create(DesignacionArbitro obj);
    DesignacionArbitro update(Long id, DesignacionArbitro obj);
    void delete(Long id);
    Page<DesignacionArbitro> listarPorPartido(Long idPartido, Pageable pageable);
    Page<DesignacionArbitro> listarPorArbitro(Long idArbitro, Pageable pageable);
}
