package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.entity.MensajeChatEquipo;
import com.example.apifutbol.entity.MiembroEquipo;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.MensajeChatEquipoRepository;
import com.example.apifutbol.repository.MiembroEquipoRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.MediaStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class MensajeChatEquipoServiceImpl {
    public record SendMessage(String mensaje) {}
    public record VoiceMessage(Integer duracionAudioSegundos) {}
    public record CaptainWriteSetting(Boolean soloCapitanPuedeEscribir) {}

    @Autowired private MensajeChatEquipoRepository repository;
    @Autowired private EquipoRepository equipoRepository;
    @Autowired private MiembroEquipoRepository miembroRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private MediaStorageService mediaStorage;

    @Transactional(readOnly = true)
    public Page<MensajeChatEquipo> listarMensajesPorEquipo(Long teamId, Long userId, Pageable pageable) {
        requireActiveMember(teamId, userId);
        return repository.findByEquipo_IdEquipoOrderByFechaEnvioDesc(teamId, pageable);
    }

    @Transactional
    public MensajeChatEquipo enviarTexto(Long teamId, Long userId, SendMessage request) {
        Equipo team = requireCanWrite(teamId, userId);
        if (request == null || request.mensaje() == null || request.mensaje().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe un mensaje antes de enviarlo.");
        }
        if (request.mensaje().length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El mensaje no puede superar 4000 caracteres.");
        }
        return repository.save(MensajeChatEquipo.builder().equipo(team)
                .remitente(usuarioRepository.getReferenceById(userId)).mensaje(request.mensaje().trim())
                .tipoMensaje(MensajeChatEquipo.TipoMensaje.TEXTO).fechaEnvio(LocalDateTime.now(ZoneOffset.UTC)).build());
    }

    @Transactional
    public MensajeChatEquipo enviarAudio(Long teamId, Long userId, MultipartFile file, Integer durationSeconds) {
        Equipo team = requireCanWrite(teamId, userId);
        if (durationSeconds == null || durationSeconds < 1 || durationSeconds > 180) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La nota de voz debe durar entre 1 y 180 segundos.");
        }
        String key = mediaStorage.saveTeamAudio(teamId, file);
        return repository.save(MensajeChatEquipo.builder().equipo(team)
                .remitente(usuarioRepository.getReferenceById(userId)).mensaje("Nota de voz")
                .tipoMensaje(MensajeChatEquipo.TipoMensaje.AUDIO).adjuntoUrl(key)
                .duracionAudioSegundos(durationSeconds).fechaEnvio(LocalDateTime.now(ZoneOffset.UTC)).build());
    }

    @Transactional
    public Equipo actualizarPermisoEscritura(Long teamId, Long actorId, CaptainWriteSetting request) {
        Equipo team = requireTeam(teamId);
        requireCaptain(team, actorId);
        if (request == null || request.soloCapitanPuedeEscribir() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica si solo el capitán puede escribir.");
        }
        team.setSoloCapitanPuedeEscribir(request.soloCapitanPuedeEscribir());
        return equipoRepository.saveAndFlush(team);
    }

    @Transactional(readOnly = true)
    public String obtenerAudio(Long messageId, Long userId) {
        MensajeChatEquipo message = repository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mensaje no encontrado."));
        requireActiveMember(message.getEquipo().getIdEquipo(), userId);
        if (message.getTipoMensaje() != MensajeChatEquipo.TipoMensaje.AUDIO || message.getAdjuntoUrl() == null
                || !message.getAdjuntoUrl().startsWith("team-audios/" + message.getEquipo().getIdEquipo() + "/")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Audio no encontrado.");
        }
        return message.getAdjuntoUrl();
    }

    @Transactional
    public void eliminarMensaje(Long idMensaje, Long actorId) {
        MensajeChatEquipo message = repository.findById(idMensaje)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mensaje no encontrado."));
        Equipo team = message.getEquipo();
        requireActiveMember(team.getIdEquipo(), actorId);
        boolean isCaptain = team.getCapitan() != null && actorId.equals(team.getCapitan().getIdUsuario());
        boolean isAuthor = message.getRemitente() != null && actorId.equals(message.getRemitente().getIdUsuario());
        if (!isCaptain && !isAuthor) throw new org.springframework.security.access.AccessDeniedException("Solo puedes eliminar tus mensajes.");
        repository.delete(message);
    }

    private Equipo requireCanWrite(Long teamId, Long userId) {
        Equipo team = requireTeam(teamId);
        requireActiveMember(teamId, userId);
        boolean isCaptain = team.getCapitan() != null && userId.equals(team.getCapitan().getIdUsuario());
        if (Boolean.TRUE.equals(team.getSoloCapitanPuedeEscribir()) && !isCaptain) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "En este chat solo puede escribir el capitán.");
        }
        return team;
    }

    private Equipo requireTeam(Long teamId) {
        return equipoRepository.findById(teamId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipo no encontrado."));
    }

    private void requireActiveMember(Long teamId, Long userId) {
        boolean isActive = miembroRepository.findByEquipo_IdEquipoAndUsuario_IdUsuario(teamId, userId)
                .filter(member -> member.getEstadoMembresia() == MiembroEquipo.EstadoMembresia.ACTIVO).isPresent();
        Equipo team = requireTeam(teamId);
        boolean isCaptain = team.getCapitan() != null && userId.equals(team.getCapitan().getIdUsuario());
        if (!isActive && !isCaptain) throw new org.springframework.security.access.AccessDeniedException("Debes ser integrante activo para usar el chat del equipo.");
    }

    private void requireCaptain(Equipo team, Long actorId) {
        if (team.getCapitan() == null || !actorId.equals(team.getCapitan().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("Solo el capitán puede cambiar los permisos del chat.");
        }
    }
}
