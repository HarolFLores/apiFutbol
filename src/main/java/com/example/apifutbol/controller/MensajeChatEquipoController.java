package com.example.apifutbol.controller;

import com.example.apifutbol.entity.Equipo;
import com.example.apifutbol.entity.MensajeChatEquipo;
import com.example.apifutbol.service.MediaStorageService;
import com.example.apifutbol.service.impl.MensajeChatEquipoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/mensajes-chat")
@CrossOrigin(origins = "*")
public class MensajeChatEquipoController {
    public record ChatMessageResponse(Long idMensaje, Long idEquipo, Long idRemitente, String remitenteNombre,
            String mensaje, String tipoMensaje, String adjuntoUrl, String audioUrl,
            Integer duracionAudioSegundos, java.time.LocalDateTime fechaEnvio) {}
    public record WritePermissionResponse(Long idEquipo, boolean soloCapitanPuedeEscribir) {}

    @Autowired private MensajeChatEquipoServiceImpl service;
    @Autowired private MediaStorageService mediaStorage;

    @GetMapping("/equipo/{idEquipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<ChatMessageResponse>> listarPorEquipo(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idEquipo,
            @RequestParam(value = "offset", defaultValue = "0") int offset,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        var pageable = PageRequest.of(Math.max(offset, 0), Math.max(1, Math.min(limit, 100)));
        return ResponseEntity.ok(service.listarMensajesPorEquipo(idEquipo, userId(jwt), pageable).map(this::toResponse));
    }

    @PostMapping("/equipo/{idEquipo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ChatMessageResponse> enviarTexto(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idEquipo, @RequestBody MensajeChatEquipoServiceImpl.SendMessage request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(service.enviarTexto(idEquipo, userId(jwt), request)));
    }

    @PostMapping(value = "/equipo/{idEquipo}/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ChatMessageResponse> enviarAudio(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idEquipo, @RequestPart("file") MultipartFile file,
            @RequestParam("duracionAudioSegundos") Integer durationSeconds) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(service.enviarAudio(idEquipo, userId(jwt), file, durationSeconds)));
    }

    @PutMapping("/equipo/{idEquipo}/solo-capitan")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<WritePermissionResponse> actualizarPermiso(@AuthenticationPrincipal Jwt jwt,
            @PathVariable Long idEquipo, @RequestBody MensajeChatEquipoServiceImpl.CaptainWriteSetting request) {
        Equipo team = service.actualizarPermisoEscritura(idEquipo, userId(jwt), request);
        return ResponseEntity.ok(new WritePermissionResponse(team.getIdEquipo(), Boolean.TRUE.equals(team.getSoloCapitanPuedeEscribir())));
    }

    @GetMapping("/{idMensaje}/audio")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InputStreamResource> obtenerAudio(@AuthenticationPrincipal Jwt jwt, @PathVariable Long idMensaje) {
        String key = service.obtenerAudio(idMensaje, userId(jwt));
        MediaType type = key.endsWith(".ogg") ? MediaType.parseMediaType("audio/ogg")
                : key.endsWith(".webm") ? MediaType.parseMediaType("audio/webm") : MediaType.parseMediaType("audio/mp4");
        return ResponseEntity.ok().contentType(type)
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(mediaStorage.open(key)));
    }

    @DeleteMapping("/{idMensaje}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> eliminarMensaje(@AuthenticationPrincipal Jwt jwt, @PathVariable Long idMensaje) {
        service.eliminarMensaje(idMensaje, userId(jwt));
        return ResponseEntity.noContent().build();
    }

    private ChatMessageResponse toResponse(MensajeChatEquipo message) {
        Long teamId = message.getEquipo() == null ? null : message.getEquipo().getIdEquipo();
        boolean audio = message.getTipoMensaje() == MensajeChatEquipo.TipoMensaje.AUDIO;
        return new ChatMessageResponse(message.getIdMensaje(), teamId,
                message.getRemitente() == null ? null : message.getRemitente().getIdUsuario(),
                message.getRemitente() == null ? "Jugador" : (message.getRemitente().getNombres() + " "
                        + message.getRemitente().getApellidos()).trim(),
                message.getMensaje(), message.getTipoMensaje() == null ? "TEXTO" : message.getTipoMensaje().name(),
                message.getAdjuntoUrl(), audio ? "/mensajes-chat/" + message.getIdMensaje() + "/audio" : null,
                message.getDuracionAudioSegundos(), message.getFechaEnvio() == null ? null
                        : message.getFechaEnvio().atZone(java.time.ZoneOffset.UTC)
                                .withZoneSameInstant(java.time.ZoneId.of("America/Lima")).toLocalDateTime());
    }

    private Long userId(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }
}
