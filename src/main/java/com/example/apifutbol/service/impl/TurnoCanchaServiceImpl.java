package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.TurnoCancha;
import com.example.apifutbol.repository.TurnoCanchaRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.service.TurnoCanchaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TurnoCanchaServiceImpl implements TurnoCanchaService {

    @Autowired
    private TurnoCanchaRepository repository;

    @Autowired
    private CanchaRepository canchaRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<TurnoCancha> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public TurnoCancha findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("TurnoCancha no encontrado."));
    }

    @Transactional
    @Override
    public TurnoCancha create(TurnoCancha obj) {
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        obj.setIdTurno(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public TurnoCancha update(Long id, TurnoCancha obj) {
        TurnoCancha existente = this.findById(id);
        if (obj.getCancha() == null || obj.getCancha().getIdCancha() == null) {
            throw new IllegalArgumentException("Debe indicar cancha.");
        }
        if (obj.getCancha() != null) {
            obj.setCancha(canchaRepository.findById(obj.getCancha().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe cancha con el ID indicado.")));
        }
        existente.setCancha(obj.getCancha());
        existente.setDiaSemana(obj.getDiaSemana());
        existente.setHoraInicio(obj.getHoraInicio());
        existente.setHoraFin(obj.getHoraFin());
        existente.setPrecioHoraTurno(obj.getPrecioHoraTurno());
        existente.setDisponible(obj.getDisponible());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        TurnoCancha existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<TurnoCancha> listarPorCancha(Long idCancha, Pageable pageable) {
        return repository.findByCancha_IdCancha(idCancha, pageable);
    }
}
