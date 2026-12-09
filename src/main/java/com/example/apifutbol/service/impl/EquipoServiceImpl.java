package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.repository.MiembroEquipoRepository;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.EquipoJugadorInvitadoRepository;
import com.example.apifutbol.entity.MiembroEquipo;
import com.example.apifutbol.service.EquipoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class EquipoServiceImpl implements EquipoService {

    @Autowired
    private EquipoRepository repository;

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MiembroEquipoRepository miembroRepository;
    @Autowired private NotificacionRepository notificacionRepository;
    @Autowired private EquipoJugadorInvitadoRepository guestRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Equipo> findAll(Pageable pageable, String search) {
        return repository.findAllWithSearch(search, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Equipo findById(Long id) {
        Equipo team = repository.findDetailedById(id)
                .orElseThrow(() -> new RuntimeException("Equipo no encontrado con ID: " + id));
        team.setInvitadosActivos((int) guestRepository.countByEquipo_IdEquipo(id));
        return team;
    }

    @Transactional(readOnly = true)
    public List<Equipo> findMine(Long userId) {
        List<Equipo> result = repository.findMembershipsForUser(userId, MiembroEquipo.EstadoMembresia.ACTIVO);
        result.forEach(team -> team.setInvitadosActivos((int) guestRepository.countByEquipo_IdEquipo(team.getIdEquipo())));
        return result;
    }

    @Transactional(readOnly = true)
    public List<UsuarioRepository.EquipoPlayerCandidate> searchPlayers(String search, Long userId) {
        String query = search == null || search.isBlank() ? null : search.trim();
        return usuarioRepository.searchPlayersForTeam(query, userId).stream().limit(30).toList();
    }

    @Transactional
    public MiembroEquipo invitePlayer(Long captainId, Long teamId, Long playerId) {
        Equipo equipo = findById(teamId);
        if (equipo.getCapitan() == null || !captainId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Sólo el capitán puede invitar jugadores a este equipo.");
        }
        if (captainId.equals(playerId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes invitarte a ti mismo.");
        var player = usuarioRepository.findById(playerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Jugador no encontrado."));
        var existing = miembroRepository.findByEquipo_IdEquipoAndUsuario_IdUsuario(teamId, playerId);
        if (existing.isPresent()) {
            MiembroEquipo member = existing.get();
            if (member.getEstadoMembresia() != MiembroEquipo.EstadoMembresia.INACTIVO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El jugador ya tiene una membresía o invitación en este equipo.");
            }
            requireRosterSpace(equipo, member.getIdMiembro());
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.PENDIENTE);
            member.setOrigenMembresia("INVITACION");
            member.setRolEnEquipo(MiembroEquipo.RolEnEquipo.TITULAR);
            member.setUsuario(player);
            return miembroRepository.save(member);
        }
        requireRosterSpace(equipo, null);
        return miembroRepository.save(MiembroEquipo.builder().equipo(equipo).usuario(player)
                .rolEnEquipo(MiembroEquipo.RolEnEquipo.TITULAR)
                .origenMembresia("INVITACION")
                .estadoMembresia(MiembroEquipo.EstadoMembresia.PENDIENTE).build());
    }

    @Transactional(readOnly = true)
    public List<MiembroEquipo> findMyInvitations(Long userId) {
        return miembroRepository.findByUsuario_IdUsuarioAndEstadoMembresiaAndOrigenMembresiaOrderByFechaIngresoDesc(
                userId, MiembroEquipo.EstadoMembresia.PENDIENTE, "INVITACION");
    }

    @Transactional
    public MiembroEquipo respondToInvitation(Long userId, Long memberId, String decision) {
        MiembroEquipo member = miembroRepository.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitación no encontrada."));
        if (member.getUsuario() == null || !userId.equals(member.getUsuario().getIdUsuario())
                || !"INVITACION".equalsIgnoreCase(member.getOrigenMembresia())) {
            throw new org.springframework.security.access.AccessDeniedException("Esta invitación no pertenece a tu cuenta.");
        }
        boolean accepting = "ACEPTAR".equalsIgnoreCase(decision);
        boolean rejecting = "RECHAZAR".equalsIgnoreCase(decision);
        if (!accepting && !rejecting) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decisión debe ser ACEPTAR o RECHAZAR.");
        }
        if (member.getEstadoMembresia() != MiembroEquipo.EstadoMembresia.PENDIENTE) {
            if (accepting && member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO) return member;
            if (rejecting && member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.INACTIVO) return member;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La invitación ya fue respondida.");
        }
        if (accepting) {
            requireRosterSpace(member.getEquipo(), member.getIdMiembro());
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.ACTIVO);
        } else {
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.INACTIVO);
        }
        MiembroEquipo saved = miembroRepository.save(member);
        if (member.getEquipo().getCapitan() != null) {
            notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                    .usuarioDestino(member.getEquipo().getCapitan())
                    .titulo("Invitación de equipo " + ("ACEPTAR".equalsIgnoreCase(decision) ? "aceptada" : "rechazada"))
                    .cuerpo(member.getUsuario().getNombres() + " " + member.getUsuario().getApellidos()
                            + ("ACEPTAR".equalsIgnoreCase(decision) ? " aceptó la invitación a " : " rechazó la invitación a ")
                            + member.getEquipo().getNombre() + ".")
                    .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.SISTEMA)
                    .rutaNavegacion("team_detail/" + member.getEquipo().getIdEquipo()).build());
        }
        return saved;
    }

    @Transactional
    public MiembroEquipo requestToJoin(Long userId, Long teamId) {
        Equipo equipo = repository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado."));
        if (equipo.getCapitan() != null && userId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya eres capitán de este equipo.");
        }
        var usuario = usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado."));
        var existing = miembroRepository.findByEquipo_IdEquipoAndUsuario_IdUsuario(teamId, userId);
        if (existing.isPresent()) {
            MiembroEquipo member = existing.get();
            if (member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO) {
                return member;
            }
            if (member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.PENDIENTE) {
                if ("INVITACION".equalsIgnoreCase(member.getOrigenMembresia())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Tienes una invitación pendiente; respóndela desde Mis equipos.");
                }
                return member;
            }
            requireRosterSpace(equipo, member.getIdMiembro());
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.PENDIENTE);
            member.setOrigenMembresia("SOLICITUD");
            member.setRolEnEquipo(MiembroEquipo.RolEnEquipo.TITULAR);
            MiembroEquipo saved = miembroRepository.save(member);
            notifyMembershipRequest(equipo, usuario);
            return saved;
        }
        requireRosterSpace(equipo, null);
        MiembroEquipo saved = miembroRepository.save(MiembroEquipo.builder().equipo(equipo).usuario(usuario)
                .rolEnEquipo(MiembroEquipo.RolEnEquipo.TITULAR)
                .origenMembresia("SOLICITUD")
                .estadoMembresia(MiembroEquipo.EstadoMembresia.PENDIENTE).build());
        notifyMembershipRequest(equipo, usuario);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<MiembroEquipo> pendingMemberships(Long captainId, Long teamId) {
        Equipo equipo = repository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado."));
        requireCaptain(equipo, captainId);
        return miembroRepository.findByEquipo_IdEquipo(teamId).stream()
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.PENDIENTE)
                .toList();
    }

    @Transactional
    public MiembroEquipo decideMembership(Long captainId, Long teamId, Long memberId, String decision) {
        Equipo equipo = repository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado."));
        requireCaptain(equipo, captainId);
        MiembroEquipo member = miembroRepository.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        if (member.getEquipo() == null || !teamId.equals(member.getEquipo().getIdEquipo())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La solicitud no pertenece a este equipo.");
        }
        boolean accepting = "ACEPTAR".equalsIgnoreCase(decision);
        boolean rejecting = "RECHAZAR".equalsIgnoreCase(decision);
        if (!accepting && !rejecting) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decisión debe ser ACEPTAR o RECHAZAR.");
        if (member.getEstadoMembresia() != MiembroEquipo.EstadoMembresia.PENDIENTE) {
            if (accepting && member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO) return member;
            if (rejecting && member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.INACTIVO) return member;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud ya fue atendida.");
        }
        if (accepting) {
            requireRosterSpace(equipo, member.getIdMiembro());
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.ACTIVO);
        } else {
            member.setEstadoMembresia(MiembroEquipo.EstadoMembresia.INACTIVO);
        }
        MiembroEquipo saved = miembroRepository.save(member);
        notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                .usuarioDestino(member.getUsuario())
                .titulo("Solicitud de equipo " + (accepting ? "aceptada" : "rechazada"))
                .cuerpo("El capitán de " + equipo.getNombre() + (accepting
                        ? " aceptó tu solicitud. Ya perteneces al equipo." : " rechazó tu solicitud."))
                .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.SISTEMA)
                .rutaNavegacion("team_detail/" + teamId).build());
        return saved;
    }

    @Transactional(readOnly = true)
    public boolean hasCompleteTeam(Long captainId) {
        return repository.findByCapitan_IdUsuario(captainId).stream().anyMatch(team -> {
            int required = minimumRoster(team.getFormatoPreferido());
            long active = miembroRepository.findByEquipo_IdEquipo(team.getIdEquipo()).stream()
                    .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO)
                    .count() + guestRepository.countByEquipo_IdEquipo(team.getIdEquipo());
            return active >= required;
        });
    }

    private void requireCaptain(Equipo equipo, Long userId) {
        if (equipo.getCapitan() == null || !userId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el capitán de este equipo puede gestionar sus solicitudes.");
        }
    }

    private void requireRosterSpace(Equipo equipo, Long ignoredPendingMemberId) {
        long reservedSlots = miembroRepository.findByEquipo_IdEquipo(equipo.getIdEquipo()).stream()
                .filter(member -> !java.util.Objects.equals(member.getIdMiembro(), ignoredPendingMemberId))
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO
                        || member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.PENDIENTE)
                .count() + guestRepository.countByEquipo_IdEquipo(equipo.getIdEquipo());
        if (reservedSlots >= teamCapacity(equipo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El equipo ya está completo.");
        }
    }

    private void notifyMembershipRequest(Equipo equipo, com.example.apifutbol.entity.Usuario player) {
        if (equipo.getCapitan() == null || equipo.getCapitan().getIdUsuario().equals(player.getIdUsuario())) return;
        notificacionRepository.save(com.example.apifutbol.entity.Notificacion.builder()
                .usuarioDestino(equipo.getCapitan())
                .titulo("Nueva solicitud para unirse al equipo")
                .cuerpo(player.getNombres() + " " + player.getApellidos() + " quiere unirse a " + equipo.getNombre() + ".")
                .tipoNotificacion(com.example.apifutbol.entity.Notificacion.TipoNotificacion.SISTEMA)
                .rutaNavegacion("team_detail/" + equipo.getIdEquipo()).build());
    }

    private int minimumRoster(String format) {
        String normalized = format == null ? "" : format.toUpperCase().replaceAll("[^0-9]", "");
        return "11".equals(normalized) ? 11 : 7;
    }

    private int defaultTeamCapacity(String format) {
        return minimumRoster(format) == 11 ? 22 : 14;
    }

    private int teamCapacity(Equipo equipo) {
        return equipo.getCapacidadPlantel() == null
                ? defaultTeamCapacity(equipo.getFormatoPreferido()) : equipo.getCapacidadPlantel();
    }

    private void validateCapacity(String format, Integer capacity, long active) {
        int minimum = minimumRoster(format);
        if (capacity == null) return;
        if (capacity <= minimum || capacity > 30) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La capacidad debe ser mayor a " + minimum + " y no superar 30 jugadores.");
        }
        if (capacity < active) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No puedes reducir el plantel por debajo de los " + active + " jugadores activos.");
        }
    }

    @Transactional
    @Override
    public Equipo create(Equipo obj) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La creación debe identificar al usuario autenticado.");
    }

    @Transactional
    public Equipo createForUser(Long userId, Equipo request) {
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del equipo es obligatorio.");
        }
        if (request.getDistrito() == null || request.getDistrito().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el distrito del equipo.");
        }
        var user = usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado."));
        String escudoUrl = clean(request.getEscudoUrl());
        Equipo equipo = Equipo.builder()
                .nombre(request.getNombre().trim())
                .abreviatura(clean(request.getAbreviatura()))
                // The production schema requires escudo_url to be NOT NULL, while
                // the team creation form allows the shield to be omitted.
                .escudoUrl(escudoUrl == null ? "" : escudoUrl)
                .ciudad(clean(request.getCiudad()))
                .distrito(clean(request.getDistrito()))
                .descripcion(clean(request.getDescripcion()))
                .formatoPreferido(clean(request.getFormatoPreferido()))
                .capacidadPlantel(request.getCapacidadPlantel() == null
                        ? defaultTeamCapacity(request.getFormatoPreferido()) : request.getCapacidadPlantel())
                .capitan(user)
                .build();
        validateCapacity(equipo.getFormatoPreferido(), equipo.getCapacidadPlantel(), 1);
        equipo = repository.save(equipo);
        miembroRepository.save(MiembroEquipo.builder().equipo(equipo).usuario(user)
                .rolEnEquipo(MiembroEquipo.RolEnEquipo.CAPITAN)
                .estadoMembresia(MiembroEquipo.EstadoMembresia.ACTIVO).build());
        return repository.findDetailedById(equipo.getIdEquipo()).orElse(equipo);
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    @Transactional
    @Override
    public Equipo update(Long id, Equipo obj) {
        Equipo update = this.findById(id);
        update.setNombre(obj.getNombre());
        update.setAbreviatura(obj.getAbreviatura());
        update.setEscudoUrl(obj.getEscudoUrl());
        update.setFormacionPredeterminada(obj.getFormacionPredeterminada());
        update.setCiudad(obj.getCiudad());
        update.setDistrito(obj.getDistrito());
        update.setDescripcion(obj.getDescripcion());
        update.setFormatoPreferido(obj.getFormatoPreferido());
        return repository.save(update);
    }

    @Transactional
    public Equipo updateOwned(Long actorId, Long id, Equipo obj) {
        Equipo update = findById(id);
        if (update.getCapitan() == null || !actorId.equals(update.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Sólo el capitán del equipo puede editarlo.");
        }
        update.setNombre(obj.getNombre().trim());
        update.setAbreviatura(clean(obj.getAbreviatura()));
        update.setEscudoUrl(clean(obj.getEscudoUrl()));
        update.setFormacionPredeterminada(obj.getFormacionPredeterminada());
        update.setCiudad(clean(obj.getCiudad()));
        update.setDistrito(clean(obj.getDistrito()));
        update.setDescripcion(clean(obj.getDescripcion()));
        String format = clean(obj.getFormatoPreferido()) == null ? update.getFormatoPreferido() : clean(obj.getFormatoPreferido());
        long active = miembroRepository.findByEquipo_IdEquipo(id).stream()
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).count()
                + guestRepository.countByEquipo_IdEquipo(id);
        Integer capacity = obj.getCapacidadPlantel() == null ? update.getCapacidadPlantel() : obj.getCapacidadPlantel();
        validateCapacity(format, capacity, active);
        update.setFormatoPreferido(format);
        update.setCapacidadPlantel(capacity);
        return repository.save(update);
    }

    @Transactional
    public Equipo updateCapacityOwned(Long actorId, Long id, Integer capacity) {
        Equipo equipo = findById(id);
        if (equipo.getCapitan() == null || !actorId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el capitán puede editar el cupo del plantel.");
        }
        long active = miembroRepository.findByEquipo_IdEquipo(id).stream()
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).count()
                + guestRepository.countByEquipo_IdEquipo(id);
        validateCapacity(equipo.getFormatoPreferido(), capacity, active);
        equipo.setCapacidadPlantel(capacity);
        return repository.save(equipo);
    }

    @Transactional
    public Equipo updateProfileOwned(Long actorId, Long id, com.example.apifutbol.controller.EquipoController.TeamProfileUpdate request) {
        Equipo equipo = findById(id);
        if (equipo.getCapitan() == null || !actorId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el capitán puede editar este equipo.");
        }
        if (request == null || request.nombre() == null || request.nombre().isBlank()
                || request.distrito() == null || request.distrito().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre y el distrito son obligatorios.");
        }
        String format = clean(request.formatoPreferido()) == null ? equipo.getFormatoPreferido() : clean(request.formatoPreferido());
        long active = miembroRepository.findByEquipo_IdEquipo(id).stream()
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).count()
                + guestRepository.countByEquipo_IdEquipo(id);
        Integer capacity = request.capacidadPlantel() == null ? teamCapacity(equipo) : request.capacidadPlantel();
        validateCapacity(format, capacity, active);
        equipo.setNombre(request.nombre().trim());
        equipo.setDistrito(request.distrito().trim());
        equipo.setDescripcion(clean(request.descripcion()));
        equipo.setFormatoPreferido(format);
        equipo.setCapacidadPlantel(capacity);
        if (clean(request.escudoUrl()) != null) equipo.setEscudoUrl(clean(request.escudoUrl()));
        return repository.saveAndFlush(equipo);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Equipo equipo = this.findById(id);
        repository.delete(equipo);
    }

    @Transactional
    public void deleteOwned(Long actorId, Long id) {
        Equipo equipo = findById(id);
        if (equipo.getCapitan() == null || !actorId.equals(equipo.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Sólo el capitán del equipo puede eliminarlo.");
        }
        repository.delete(equipo);
    }
}
