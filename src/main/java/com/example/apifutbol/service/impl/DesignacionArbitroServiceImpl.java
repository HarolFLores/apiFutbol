package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.DesignacionArbitro;
import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.entity.Partido;
import com.example.apifutbol.repository.DesignacionArbitroRepository;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.service.DesignacionArbitroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class DesignacionArbitroServiceImpl implements DesignacionArbitroService {

    @Autowired
    private DesignacionArbitroRepository repository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Autowired
    private NotificacionRepository notificacionRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public DesignacionArbitro findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("DesignacionArbitro no encontrado."));
    }

    @Transactional
    @Override
    public DesignacionArbitro create(DesignacionArbitro obj) {
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        Partido partido = partidoRepository.findById(obj.getPartido().getIdPartido())
                .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado."));
        obj.setPartido(partido);

        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        var arbitro = perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado."));
        obj.setArbitro(arbitro);

        if (obj.getMontoHonorario() == null) {
            obj.setMontoHonorario(arbitro.getTarifaPorPartido());
        }
        if (obj.getEstadoAceptacion() == null) {
            obj.setEstadoAceptacion(DesignacionArbitro.EstadoAceptacion.SOLICITADO);
        }
        obj.setIdDesignacion(null);
        DesignacionArbitro saved = repository.save(obj);

        if (arbitro.getUsuario() != null) {
            String matchTitle = partido.getNombrePartido() != null && !partido.getNombrePartido().isBlank()
                    ? partido.getNombrePartido()
                    : "Partido #" + partido.getIdPartido();
            notificacionRepository.save(Notificacion.builder()
                    .usuarioDestino(arbitro.getUsuario())
                    .titulo("Nueva invitación para arbitrar")
                    .cuerpo("Te han convocado para dirigir " + matchTitle + " (" + partido.getFechaPartido() + ").")
                    .tipoNotificacion(Notificacion.TipoNotificacion.DESIGNACION_ARBITRAL)
                    .rutaNavegacion("arbitro")
                    .leido(false)
                    .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                    .build());
        }
        return saved;
    }

    @Transactional
    public DesignacionArbitro decidirDesignacion(Long id, Long userId, String decision) {
        DesignacionArbitro designacion = this.findById(id);
        if (designacion.getArbitro() == null || !userId.equals(designacion.getArbitro().getIdArbitro())) {
            throw new AccessDeniedException("Solo el árbitro designado puede responder a esta solicitud.");
        }
        String normalized = decision == null ? "" : decision.trim().toUpperCase();
        boolean accepted;
        if ("ACEPTAR".equals(normalized) || "ACEPTADO".equals(normalized)) {
            designacion.setEstadoAceptacion(DesignacionArbitro.EstadoAceptacion.ACEPTADO);
            accepted = true;
        } else if ("RECHAZAR".equals(normalized) || "RECHAZADO".equals(normalized)) {
            designacion.setEstadoAceptacion(DesignacionArbitro.EstadoAceptacion.RECHAZADO);
            accepted = false;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La decisión debe ser ACEPTAR o RECHAZAR.");
        }

        DesignacionArbitro saved = repository.save(designacion);
        Partido partido = designacion.getPartido();
        if (partido != null) {
            if (accepted) {
                partido.setArbitro(designacion.getArbitro());
            } else if (partido.getArbitro() != null
                    && designacion.getArbitro().getIdArbitro().equals(partido.getArbitro().getIdArbitro())) {
                partido.setArbitro(null);
            }
            partidoRepository.save(partido);

            if (partido.getCreador() != null) {
                String refName = designacion.getArbitro().getUsuario() != null
                        ? (designacion.getArbitro().getUsuario().getNombres() + " " + designacion.getArbitro().getUsuario().getApellidos()).trim()
                        : "El árbitro";
                String matchLabel = partido.getNombrePartido() != null && !partido.getNombrePartido().isBlank()
                        ? partido.getNombrePartido()
                        : "Partido #" + partido.getIdPartido();
                notificacionRepository.save(Notificacion.builder()
                        .usuarioDestino(partido.getCreador())
                        .titulo(accepted ? "Árbitro confirmó el partido" : "Árbitro rechazó la designación")
                        .cuerpo(refName + (accepted ? " aceptó dirigir " : " rechazó dirigir ") + matchLabel + ".")
                        .tipoNotificacion(Notificacion.TipoNotificacion.DESIGNACION_ARBITRAL)
                        .rutaNavegacion("partidos/" + partido.getIdPartido())
                        .leido(false)
                        .fechaCreacion(LocalDateTime.now(ZoneId.of("America/Lima")))
                        .build());
            }
        }
        return saved;
    }

    @Transactional
    @Override
    public DesignacionArbitro update(Long id, DesignacionArbitro obj) {
        DesignacionArbitro existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        if (obj.getArbitro() == null || obj.getArbitro().getIdArbitro() == null) {
            throw new IllegalArgumentException("Debe indicar arbitro.");
        }
        obj.setArbitro(perfilArbitroRepository.findById(obj.getArbitro().getIdArbitro())
                .orElseThrow(() -> new IllegalArgumentException("No existe arbitro con el ID indicado.")));

        existente.setPartido(obj.getPartido());
        existente.setArbitro(obj.getArbitro());
        existente.setMontoHonorario(obj.getMontoHonorario());
        existente.setEstadoAceptacion(obj.getEstadoAceptacion());
        existente.setEstadoPagoHonorario(obj.getEstadoPagoHonorario());
        existente.setFechaPago(obj.getFechaPago());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        DesignacionArbitro existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<DesignacionArbitro> listarPorArbitro(Long idArbitro, Pageable pageable) {
        return repository.findByArbitro_IdArbitro(idArbitro, pageable);
    }
}
