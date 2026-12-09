package com.example.apifutbol.service;

import com.example.apifutbol.entity.MiembroEquipo;
import java.math.BigDecimal;
import java.util.List;

public interface MiembroEquipoService {
    List<MiembroEquipo> listarPorEquipo(Long idEquipo);
    MiembroEquipo agregarJugadorAEquipo(MiembroEquipo miembro, Long actorId);
    MiembroEquipo actualizarCoordenadas(Long idMiembro, BigDecimal coordX, BigDecimal coordY, Long actorId);
    void eliminarMiembro(Long idMiembro, Long actorId);

    MiembroEquipo findById(Long id);
    MiembroEquipo update(Long id, MiembroEquipo obj, Long actorId);
}
