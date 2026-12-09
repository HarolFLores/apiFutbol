package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.MiembroEquipo;
import com.example.apifutbol.repository.MiembroEquipoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.service.MiembroEquipoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MiembroEquipoServiceImpl implements MiembroEquipoService {
    @Autowired
    private MiembroEquipoRepository repository;
    @Autowired private EquipoRepository equipoRepository;

    @Transactional(readOnly = true)
    @Override
    public List<MiembroEquipo> listarPorEquipo(Long idEquipo) {
        return repository.findByEquipo_IdEquipo(idEquipo);
    }

    @Transactional
    @Override
    public MiembroEquipo agregarJugadorAEquipo(MiembroEquipo miembro, Long actorId) {
        if (miembro == null || miembro.getEquipo() == null || miembro.getEquipo().getIdEquipo() == null
                || miembro.getUsuario() == null || miembro.getUsuario().getIdUsuario() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Equipo y jugador son obligatorios.");
        }
        var team = equipoRepository.findById(miembro.getEquipo().getIdEquipo())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Equipo no encontrado."));
        requireCaptain(team.getCapitan() == null ? null : team.getCapitan().getIdUsuario(), actorId);
        long active = repository.findByEquipo_IdEquipo(team.getIdEquipo()).stream()
                .filter(existing -> existing.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO
                        || existing.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.PENDIENTE).count();
        int capacity = team.getCapacidadPlantel() == null
                ? (team.getFormatoPreferido() != null && team.getFormatoPreferido().contains("11") ? 22 : 14)
                : team.getCapacidadPlantel();
        if (active >= capacity) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "El equipo ya está completo.");
        }
        boolean yaExiste = repository.existsByEquipo_IdEquipoAndUsuario_IdUsuario(
                miembro.getEquipo().getIdEquipo(),
                miembro.getUsuario().getIdUsuario()
        );
        if (yaExiste) {
            throw new RuntimeException("El jugador ya forma parte de este equipo.");
        }
        return repository.save(miembro);
    }

    @Transactional
    @Override
    public MiembroEquipo actualizarCoordenadas(Long idMiembro, BigDecimal coordX, BigDecimal coordY, Long actorId) {
        MiembroEquipo miembro = repository.findById(idMiembro)
                .orElseThrow(() -> new RuntimeException("Miembro de equipo no encontrado con ID: " + idMiembro));
        requireCaptain(miembro.getEquipo() == null || miembro.getEquipo().getCapitan() == null ? null
                : miembro.getEquipo().getCapitan().getIdUsuario(), actorId);

        miembro.setCoordX(coordX);
        miembro.setCoordY(coordY);
        return repository.save(miembro);
    }

    @Transactional
    @Override
    public void eliminarMiembro(Long idMiembro, Long actorId) {
        MiembroEquipo miembro = repository.findById(idMiembro)
                .orElseThrow(() -> new RuntimeException("Miembro no encontrado con ID: " + idMiembro));
        requireCaptain(miembro.getEquipo() == null || miembro.getEquipo().getCapitan() == null ? null
                : miembro.getEquipo().getCapitan().getIdUsuario(), actorId);
        if (miembro.getEquipo() != null && miembro.getEquipo().getCapitan() != null
                && miembro.getEquipo().getCapitan().getIdUsuario().equals(miembro.getUsuario().getIdUsuario())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "No puedes retirar al capitán del equipo.");
        }
        miembro.setEstadoMembresia(MiembroEquipo.EstadoMembresia.INACTIVO);
        repository.save(miembro);
    }

    @Transactional(readOnly = true)
    @Override
    public MiembroEquipo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Miembro de equipo no encontrado con ID: " + id));
    }

    @Transactional
    @Override
    public MiembroEquipo update(Long id, MiembroEquipo obj, Long actorId) {
        MiembroEquipo existente = this.findById(id);
        requireCaptain(existente.getEquipo() == null || existente.getEquipo().getCapitan() == null ? null
                : existente.getEquipo().getCapitan().getIdUsuario(), actorId);
        if (existente.getEstadoMembresia() != MiembroEquipo.EstadoMembresia.ACTIVO) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Solo puedes ajustar tácticas de integrantes activos.");
        }
        if (!MiembroEquipo.RolEnEquipo.CAPITAN.equals(existente.getRolEnEquipo())
                && obj.getRolEnEquipo() != MiembroEquipo.RolEnEquipo.CAPITAN) {
            existente.setRolEnEquipo(obj.getRolEnEquipo());
        }
        existente.setDorsal(obj.getDorsal());
        existente.setCoordX(obj.getCoordX());
        existente.setCoordY(obj.getCoordY());
        return repository.save(existente);
    }

    private void requireCaptain(Long teamCaptainId, Long actorId) {
        if (teamCaptainId == null || !teamCaptainId.equals(actorId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Solo el capitán de este equipo puede realizar esta acción.");
        }
    }
}
