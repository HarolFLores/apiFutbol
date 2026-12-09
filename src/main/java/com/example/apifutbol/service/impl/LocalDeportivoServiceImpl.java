package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.LocalDeportivo;
import com.example.apifutbol.repository.LocalDeportivoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.TurnoCanchaRepository;
import com.example.apifutbol.entity.Cancha;
import com.example.apifutbol.entity.TurnoCancha;
import com.example.apifutbol.service.CanchaInventoryService;
import com.example.apifutbol.service.LocalDeportivoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class LocalDeportivoServiceImpl implements LocalDeportivoService {

    @Autowired
    private LocalDeportivoRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CanchaInventoryService canchaInventoryService;

    @Autowired
    private CanchaRepository canchaRepository;

    @Autowired
    private TurnoCanchaRepository turnoCanchaRepository;

    @Transactional
    public LocalDeportivo findOwnerVenue(Long ownerId) {
        LocalDeportivo venue = repository.findFirstByPropietario_IdUsuarioAndEstadoOrderByIdLocalAsc(ownerId, LocalDeportivo.Estado.ACTIVO)
                .orElseThrow(() -> new IllegalArgumentException("No hay una sede registrada para esta cuenta."));
        // Repara sedes registradas antes de que la sincronización de canchas existiera.
        canchaInventoryService.ensureConfiguredCourts(venue);
        return venue;
    }

    @Transactional
    public LocalDeportivo saveVenue(LocalDeportivo venue) {
        LocalDeportivo saved = repository.save(venue);
        canchaInventoryService.ensureConfiguredCourts(saved);
        return saved;
    }

    @Transactional
    public LocalDeportivo updateOwnerSettings(Long ownerId, LocalDeportivo changes) {
        LocalDeportivo venue = findOwnerVenue(ownerId);
        String previousHours = venue.getHorarioAtencion();
        Integer previousCourtCount = venue.getCantidadCanchas();
        BigDecimal previousDayRate = venue.getPrecioDiurno();
        BigDecimal previousNightRate = venue.getPrecioNocturno();
        if (changes.getNombreComercial() != null) venue.setNombreComercial(changes.getNombreComercial().trim());
        if (changes.getDireccion() != null) venue.setDireccion(changes.getDireccion().trim());
        if (changes.getDistrito() != null) venue.setDistrito(changes.getDistrito().trim());
        if (changes.getGoogleMapsUrl() != null) venue.setGoogleMapsUrl(changes.getGoogleMapsUrl().trim());
        if (changes.getCantidadCanchas() != null) venue.setCantidadCanchas(changes.getCantidadCanchas());
        if (changes.getFutbol11Habilitado() != null) venue.setFutbol11Habilitado(changes.getFutbol11Habilitado());
        if (changes.getPrecioDiurno() != null) venue.setPrecioDiurno(changes.getPrecioDiurno());
        if (changes.getPrecioNocturno() != null) venue.setPrecioNocturno(changes.getPrecioNocturno());
        venue.setPrecioDiurnoF11(changes.getPrecioDiurnoF11());
        venue.setPrecioNocturnoF11(changes.getPrecioNocturnoF11());
        venue.setNombreCanchaVip(changes.getNombreCanchaVip());
        venue.setPrecioCanchaVip(changes.getPrecioCanchaVip());
        if (changes.getHorarioAtencion() != null) venue.setHorarioAtencion(changes.getHorarioAtencion());
        if (changes.getYapeNumero() != null) venue.setYapeNumero(changes.getYapeNumero());
        if (changes.getYapeActivo() != null) venue.setYapeActivo(changes.getYapeActivo());
        if (changes.getPlinNumero() != null) venue.setPlinNumero(changes.getPlinNumero());
        if (changes.getPlinActivo() != null) venue.setPlinActivo(changes.getPlinActivo());
        if (changes.getTitularMediosPago() != null) venue.setTitularMediosPago(changes.getTitularMediosPago());
        LocalDeportivo saved = repository.save(venue);
        canchaInventoryService.ensureConfiguredCourts(saved);
        if (!java.util.Objects.equals(previousHours, saved.getHorarioAtencion())
                || !java.util.Objects.equals(previousCourtCount, saved.getCantidadCanchas())
                || !java.util.Objects.equals(previousDayRate, saved.getPrecioDiurno())
                || !java.util.Objects.equals(previousNightRate, saved.getPrecioNocturno())) {
            synchronizeConfiguredCourtHours(saved);
        }
        return saved;
    }

    @Transactional
    public LocalDeportivo updateOwnedVenue(Long ownerId, Long venueId, LocalDeportivo changes) {
        LocalDeportivo venue = repository.findById(venueId)
                .orElseThrow(() -> new IllegalArgumentException("Sede no encontrada."));
        if (!venue.getPropietario().getIdUsuario().equals(ownerId)) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes editar una sede ajena.");
        }
        if (venue.getEstado() != LocalDeportivo.Estado.ACTIVO) {
            throw new IllegalArgumentException("La sede está inactiva.");
        }
        return applyChanges(venue, changes);
    }

    private LocalDeportivo applyChanges(LocalDeportivo venue, LocalDeportivo changes) {
        if (changes.getNombreComercial() != null) venue.setNombreComercial(changes.getNombreComercial().trim());
        if (changes.getDireccion() != null) venue.setDireccion(changes.getDireccion().trim());
        if (changes.getDistrito() != null) venue.setDistrito(changes.getDistrito().trim());
        if (changes.getGoogleMapsUrl() != null) venue.setGoogleMapsUrl(changes.getGoogleMapsUrl().trim());
        if (changes.getRuc() != null) venue.setRuc(changes.getRuc().trim());
        if (changes.getCantidadCanchas() != null) venue.setCantidadCanchas(changes.getCantidadCanchas());
        if (changes.getFutbol11Habilitado() != null) venue.setFutbol11Habilitado(changes.getFutbol11Habilitado());
        if (changes.getPrecioDiurno() != null) venue.setPrecioDiurno(changes.getPrecioDiurno());
        if (changes.getPrecioNocturno() != null) venue.setPrecioNocturno(changes.getPrecioNocturno());
        if (changes.getPrecioDiurnoF11() != null) venue.setPrecioDiurnoF11(changes.getPrecioDiurnoF11());
        if (changes.getPrecioNocturnoF11() != null) venue.setPrecioNocturnoF11(changes.getPrecioNocturnoF11());
        if (changes.getNombreCanchaVip() != null) venue.setNombreCanchaVip(changes.getNombreCanchaVip());
        if (changes.getPrecioCanchaVip() != null) venue.setPrecioCanchaVip(changes.getPrecioCanchaVip());
        if (changes.getHorarioAtencion() != null) venue.setHorarioAtencion(changes.getHorarioAtencion());
        if (changes.getYapeNumero() != null) venue.setYapeNumero(changes.getYapeNumero());
        if (changes.getYapeActivo() != null) venue.setYapeActivo(changes.getYapeActivo());
        if (changes.getPlinNumero() != null) venue.setPlinNumero(changes.getPlinNumero());
        if (changes.getPlinActivo() != null) venue.setPlinActivo(changes.getPlinActivo());
        if (changes.getTitularMediosPago() != null) venue.setTitularMediosPago(changes.getTitularMediosPago());
        LocalDeportivo saved = repository.save(venue);
        canchaInventoryService.ensureConfiguredCourts(saved);
        return saved;
    }

    @Transactional
    public void deactivateOwnerVenue(Long ownerId) {
        LocalDeportivo venue = findOwnerVenue(ownerId);
        venue.setEstado(LocalDeportivo.Estado.INACTIVO);
        repository.save(venue);
    }

    @Transactional
    public void deactivateOwnedVenue(Long ownerId, Long venueId) {
        LocalDeportivo venue = repository.findById(venueId)
                .orElseThrow(() -> new IllegalArgumentException("Sede no encontrada."));
        if (!venue.getPropietario().getIdUsuario().equals(ownerId)) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes eliminar una sede ajena.");
        }
        venue.setEstado(LocalDeportivo.Estado.INACTIVO);
        repository.save(venue);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<LocalDeportivo> findAll(Pageable pageable) {
        return repository.findByEstadoAndPropietario_EmailVerificado(LocalDeportivo.Estado.ACTIVO, true, pageable);
    }

    @Transactional
    public LocalDeportivo createForOwner(Long ownerId, LocalDeportivo obj) {
        obj.setPropietario(usuarioRepository.findById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado.")));
        obj.setIdLocal(null);
        obj.setEstado(LocalDeportivo.Estado.ACTIVO);
        LocalDeportivo saved = repository.save(obj);
        canchaInventoryService.ensureConfiguredCourts(saved);
        synchronizeConfiguredCourtHours(saved);
        return saved;
    }

    /**
     * horario_atencion supports a structured value written by the owner settings UI:
     * LV=07:00-23:00;FS=06:00-23:00. It materializes the weekly windows into
     * turnos_cancha so match availability and reservation screens use the same source.
     */
    private void synchronizeConfiguredCourtHours(LocalDeportivo venue) {
        String value = venue.getHorarioAtencion();
        if (value == null || !(value.startsWith("LV=") && value.contains(";FS="))) return;

        String[] groups = value.split(";", -1);
        String weekdayRange = groups[0].substring(3).trim();
        String weekendRange = groups[1].substring(3).trim();
        java.time.LocalTime[] weekday = parseRange(weekdayRange);
        java.time.LocalTime[] weekend = parseRange(weekendRange);
        var courts = canchaRepository.findByLocal_IdLocalOrderByIdCanchaAsc(venue.getIdLocal());

        for (Cancha court : courts) turnoCanchaRepository.deleteByCancha_IdCancha(court.getIdCancha());
        java.util.List<TurnoCancha> shifts = new java.util.ArrayList<>();
        for (Cancha court : courts) {
            for (byte day = 1; day <= 7; day++) {
                java.time.LocalTime[] range = day <= 5 ? weekday : weekend;
                if (range == null) continue;
                addPricedWindows(shifts, venue, court, day, range[0], range[1]);
            }
        }
        if (!shifts.isEmpty()) turnoCanchaRepository.saveAll(shifts);
    }

    private java.time.LocalTime[] parseRange(String value) {
        if (value.isBlank()) return null;
        String[] endpoints = value.split("-", -1);
        if (endpoints.length != 2) throw new IllegalArgumentException("Usa el formato HH:mm-HH:mm para los horarios.");
        try {
            java.time.LocalTime start = java.time.LocalTime.parse(endpoints[0].trim());
            java.time.LocalTime end = java.time.LocalTime.parse(endpoints[1].trim());
            if (!end.isAfter(start)) throw new IllegalArgumentException("La hora de cierre debe ser posterior a la apertura.");
            return new java.time.LocalTime[] { start, end };
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Usa horas válidas en formato HH:mm.");
        }
    }

    private void addPricedWindows(java.util.List<TurnoCancha> target, LocalDeportivo venue, Cancha court,
            byte day, java.time.LocalTime start, java.time.LocalTime end) {
        java.time.LocalTime evening = java.time.LocalTime.of(18, 0);
        if (start.isBefore(evening) && end.isAfter(evening)) {
            addShift(target, venue, court, day, start, evening, false);
            addShift(target, venue, court, day, evening, end, true);
        } else addShift(target, venue, court, day, start, end, !start.isBefore(evening));
    }

    private void addShift(java.util.List<TurnoCancha> target, LocalDeportivo venue, Cancha court, byte day,
            java.time.LocalTime start, java.time.LocalTime end, boolean night) {
        if (!end.isAfter(start)) return;
        BigDecimal rate = night ? venue.getPrecioNocturno() : venue.getPrecioDiurno();
        if (rate == null || rate.signum() <= 0) rate = court.getPrecioBaseHora();
        if (rate == null || rate.signum() < 0) rate = BigDecimal.ZERO;
        target.add(TurnoCancha.builder().cancha(court).diaSemana(day).horaInicio(start).horaFin(end)
                .precioHoraTurno(rate).disponible(true).build());
    }

    @Transactional(readOnly = true)
    @Override
    public LocalDeportivo findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("LocalDeportivo no encontrado."));
    }

    @Transactional(readOnly = true)
    public LocalDeportivo findPublicById(Long id) {
        LocalDeportivo venue = findById(id);
        if (venue.getEstado() != LocalDeportivo.Estado.ACTIVO
                || !Boolean.TRUE.equals(venue.getPropietario().getEmailVerificado())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Sede no encontrada.");
        }
        return venue;
    }

    @Transactional
    @Override
    public LocalDeportivo create(LocalDeportivo obj) {
        if (obj.getPropietario() == null || obj.getPropietario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar propietario.");
        }
        if (obj.getPropietario() != null) {
            obj.setPropietario(usuarioRepository.findById(obj.getPropietario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe propietario con el ID indicado.")));
        }
        obj.setIdLocal(null);
        return repository.save(obj);
    }

    @Transactional
    @Override
    public LocalDeportivo update(Long id, LocalDeportivo obj) {
        LocalDeportivo existente = this.findById(id);
        if (obj.getPropietario() == null || obj.getPropietario().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar propietario.");
        }
        if (obj.getPropietario() != null) {
            obj.setPropietario(usuarioRepository.findById(obj.getPropietario().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe propietario con el ID indicado.")));
        }
        existente.setPropietario(obj.getPropietario());
        existente.setNombreComercial(obj.getNombreComercial());
        existente.setRuc(obj.getRuc());
        existente.setDireccion(obj.getDireccion());
        existente.setDistrito(obj.getDistrito());
        existente.setGoogleMapsUrl(obj.getGoogleMapsUrl());
        existente.setCantidadCanchas(obj.getCantidadCanchas());
        existente.setFutbol11Habilitado(obj.getFutbol11Habilitado());
        existente.setPrecioDiurno(obj.getPrecioDiurno());
        existente.setPrecioNocturno(obj.getPrecioNocturno());
        existente.setPrecioDiurnoF11(obj.getPrecioDiurnoF11());
        existente.setPrecioNocturnoF11(obj.getPrecioNocturnoF11());
        existente.setNombreCanchaVip(obj.getNombreCanchaVip());
        existente.setPrecioCanchaVip(obj.getPrecioCanchaVip());
        existente.setHorarioAtencion(obj.getHorarioAtencion());
        existente.setYapeNumero(obj.getYapeNumero());
        existente.setYapeActivo(obj.getYapeActivo());
        existente.setPlinNumero(obj.getPlinNumero());
        existente.setPlinActivo(obj.getPlinActivo());
        existente.setTitularMediosPago(obj.getTitularMediosPago());
        existente.setLatitud(obj.getLatitud());
        existente.setLongitud(obj.getLongitud());
        existente.setTelefonoContacto(obj.getTelefonoContacto());
        existente.setTieneEstacionamiento(obj.getTieneEstacionamiento());
        existente.setTieneDuchas(obj.getTieneDuchas());
        existente.setTieneKiosco(obj.getTieneKiosco());
        existente.setFotoPortadaUrl(obj.getFotoPortadaUrl());
        existente.setCalificacionPromedio(obj.getCalificacionPromedio());
        existente.setEstado(obj.getEstado());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        LocalDeportivo existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<LocalDeportivo> listarPorPropietario(Long idPropietario, Pageable pageable) {
        return repository.findByPropietario_IdUsuario(idPropietario, pageable);
    }
}
