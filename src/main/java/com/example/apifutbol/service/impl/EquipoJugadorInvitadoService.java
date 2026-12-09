package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.entity.EquipoJugadorInvitado;
import com.example.apifutbol.entity.MiembroEquipo;
import com.example.apifutbol.repository.EquipoJugadorInvitadoRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.MiembroEquipoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@Service
public class EquipoJugadorInvitadoService {
    public record GuestRequest(String nombre, String posicion, Integer dorsal, Integer ratingEstimado) {}
    public record TacticsRequest(Boolean titular, BigDecimal coordX, BigDecimal coordY) {}

    private final EquipoJugadorInvitadoRepository guests;
    private final EquipoRepository teams;
    private final MiembroEquipoRepository members;

    public EquipoJugadorInvitadoService(EquipoJugadorInvitadoRepository guests, EquipoRepository teams,
                                       MiembroEquipoRepository members) {
        this.guests = guests; this.teams = teams; this.members = members;
    }

    @Transactional(readOnly = true)
    public List<EquipoJugadorInvitado> list(Long teamId, Long userId) {
        // Public match details need to render both squads, including anonymous
        // guest players. This endpoint is read-only; edits remain captain-only.
        requireTeam(teamId);
        return guests.findByEquipo_IdEquipoOrderByIdInvitadoAsc(teamId);
    }

    @Transactional
    public EquipoJugadorInvitado add(Long teamId, Long captainId, GuestRequest request) {
        Equipo team = requireTeam(teamId);
        requireCaptain(team, captainId);
        if (request == null || request.nombre() == null || request.nombre().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa el nombre del jugador invitado.");
        long active = members.findByEquipo_IdEquipo(teamId).stream()
                .filter(m -> m.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).count();
        if (active + guests.countByEquipo_IdEquipo(teamId) >= capacity(team))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El equipo ya está completo.");
        if (request.dorsal() != null && (request.dorsal() < 1 || request.dorsal() > 99))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El dorsal debe estar entre 1 y 99.");
        return guests.save(EquipoJugadorInvitado.builder().equipo(team).nombre(request.nombre().trim())
                .posicion(clean(request.posicion())).dorsal(request.dorsal())
                .ratingEstimado(request.ratingEstimado() == null ? 70 : Math.max(40, Math.min(99, request.ratingEstimado())))
                .titular(false).build());
    }

    @Transactional
    public EquipoJugadorInvitado tactics(Long teamId, Long guestId, Long captainId, TacticsRequest request) {
        Equipo team = requireTeam(teamId); requireCaptain(team, captainId);
        if (request == null || request.titular() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona titular o suplente.");
        EquipoJugadorInvitado guest = guests.findByIdInvitadoAndEquipo_IdEquipo(guestId, teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitado no encontrado."));
        guest.setTitular(request.titular());
        if (request.coordX() != null) guest.setCoordX(clamp(request.coordX()));
        if (request.coordY() != null) guest.setCoordY(clamp(request.coordY()));
        return guests.save(guest);
    }

    @Transactional
    public void remove(Long teamId, Long guestId, Long captainId) {
        Equipo team = requireTeam(teamId); requireCaptain(team, captainId);
        EquipoJugadorInvitado guest = guests.findByIdInvitadoAndEquipo_IdEquipo(guestId, teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitado no encontrado."));
        guests.delete(guest);
    }

    @Transactional(readOnly = true)
    public long count(Long teamId) { return guests.countByEquipo_IdEquipo(teamId); }

    private Equipo requireTeam(Long id) { return teams.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado.")); }
    private void requireCaptain(Equipo team, Long userId) { if (team.getCapitan() == null || !userId.equals(team.getCapitan().getIdUsuario())) throw new AccessDeniedException("Solo el capitán puede gestionar jugadores invitados."); }
    private void requireMember(Equipo team, Long userId) {
        boolean captain = team.getCapitan() != null && userId.equals(team.getCapitan().getIdUsuario());
        boolean active = members.findByEquipo_IdEquipoAndUsuario_IdUsuario(team.getIdEquipo(), userId)
                .filter(m -> m.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).isPresent();
        if (!captain && !active) throw new AccessDeniedException("Debes ser integrante activo para consultar la plantilla.");
    }
    private int capacity(Equipo team) { return team.getCapacidadPlantel() == null ? 14 : team.getCapacidadPlantel(); }
    private String clean(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    private BigDecimal clamp(BigDecimal v) { return v.max(BigDecimal.ZERO).min(BigDecimal.ONE); }
}
