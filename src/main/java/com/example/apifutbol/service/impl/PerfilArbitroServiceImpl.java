package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.DisponibilidadArbitro;
import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.entity.PerfilArbitro;
import com.example.apifutbol.repository.DisponibilidadArbitroRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.PerfilArbitroService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PerfilArbitroServiceImpl implements PerfilArbitroService {

    @Autowired
    private PerfilArbitroRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private DisponibilidadArbitroRepository disponibilidadRepository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<PerfilArbitro> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<PerfilArbitro> findAvailableForSlot(LocalDate fecha, LocalTime horaInicio, Integer duracionHoras) {
        if (fecha == null || horaInicio == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica la fecha y hora del partido.");
        }
        int hours = (duracionHoras == null || duracionHoras < 1) ? 1 : Math.min(duracionHoras, 5);
        LocalTime horaFin = horaInicio.plusHours(hours);

        Map<Long, PerfilArbitro> candidates = new LinkedHashMap<>();
        for (DisponibilidadArbitro slot : disponibilidadRepository.findAll()) {
            if (slot.getArbitro() == null || slot.getEstado() != DisponibilidadArbitro.Estado.LIBRE) continue;
            if (!fecha.equals(slot.getFecha())) continue;
            if (slot.getHoraInicio() == null || slot.getHoraFin() == null) continue;
            if (!horaInicio.isBefore(slot.getHoraInicio()) && !horaFin.isAfter(slot.getHoraFin())) {
                candidates.put(slot.getArbitro().getIdArbitro(), slot.getArbitro());
            }
        }

        List<PerfilArbitro> result = new ArrayList<>();
        for (PerfilArbitro ref : candidates.values()) {
            List<Partido> assigned = partidoRepository
                    .findByArbitro_IdArbitro(ref.getIdArbitro(), Pageable.unpaged()).getContent();
            boolean hasConflict = assigned.stream().anyMatch(m -> {
                if (!fecha.equals(m.getFechaPartido()) || m.getHoraPartido() == null) return false;
                if (m.getEstadoPartido() == Partido.EstadoPartido.CANCELADO
                        || m.getEstadoPartido() == Partido.EstadoPartido.SUSPENDIDO) {
                    return false;
                }
                int mHours = (m.getDuracionHoras() == null || m.getDuracionHoras() < 1) ? 1 : m.getDuracionHoras();
                LocalTime mStart = m.getHoraPartido();
                LocalTime mEnd = mStart.plusHours(mHours);
                return mStart.isBefore(horaFin) && mEnd.isAfter(horaInicio);
            });
            if (!hasConflict) {
                result.add(ref);
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<DisponibilidadArbitro> listAvailableSlotsForReferee(Long refereeId) {
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        return disponibilidadRepository.findAll().stream()
                .filter(d -> d.getArbitro() != null
                        && refereeId.equals(d.getArbitro().getIdArbitro())
                        && d.getEstado() == DisponibilidadArbitro.Estado.LIBRE
                        && d.getFecha() != null
                        && !d.getFecha().isBefore(today))
                .sorted(Comparator.comparing(DisponibilidadArbitro::getFecha)
                        .thenComparing(DisponibilidadArbitro::getHoraInicio))
                .toList();
    }

    @Transactional
    public DisponibilidadArbitro addAvailabilityForReferee(
            Long refereeId,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin) {
        if (fecha == null || horaInicio == null || horaFin == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completa fecha, hora de inicio y hora de fin.");
        }
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        if (fecha.isBefore(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha debe ser hoy o futura.");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La hora de fin debe ser posterior a la de inicio.");
        }
        PerfilArbitro arbitro = repository.findById(refereeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No tienes perfil de árbitro registrado."));

        DisponibilidadArbitro slot = DisponibilidadArbitro.builder()
                .arbitro(arbitro)
                .fecha(fecha)
                .horaInicio(horaInicio)
                .horaFin(horaFin)
                .estado(DisponibilidadArbitro.Estado.LIBRE)
                .build();
        return disponibilidadRepository.save(slot);
    }

    @Transactional
    public void deleteAvailabilityForReferee(Long refereeId, Long availabilityId) {
        DisponibilidadArbitro slot = disponibilidadRepository.findById(availabilityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Horario no encontrado."));
        if (slot.getArbitro() == null || !refereeId.equals(slot.getArbitro().getIdArbitro())) {
            throw new AccessDeniedException("Solo puedes eliminar tus propios horarios disponibles.");
        }
        disponibilidadRepository.delete(slot);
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
        obj.setUsuario(usuarioRepository.findById(obj.getUsuario().getIdUsuario())
                .orElseThrow(() -> new IllegalArgumentException("No existe usuario con el ID indicado.")));
        obj.setIdArbitro(obj.getUsuario().getIdUsuario());
        if (repository.existsById(obj.getIdArbitro())) {
            throw new IllegalArgumentException("El usuario ya tiene un perfil de árbitro.");
        }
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
