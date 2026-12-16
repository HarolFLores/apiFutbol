package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.Notificacion;
import com.example.apifutbol.repository.NotificacionRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.NotificacionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionServiceImpl implements NotificacionService {

    @Autowired
    private NotificacionRepository repository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<Notificacion> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Notificacion findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notificacion no encontrado."));
    }

    @Transactional
    @Override
    public Notificacion create(Notificacion obj) {
        if (obj.getUsuarioDestino() == null || obj.getUsuarioDestino().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioDestino.");
        }
        if (obj.getUsuarioDestino() != null) {
            obj.setUsuarioDestino(usuarioRepository.findById(obj.getUsuarioDestino().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioDestino con el ID indicado.")));
        }
        obj.setIdNotificacion(null);
        obj.setFechaCreacion(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public Notificacion update(Long id, Notificacion obj) {
        Notificacion existente = this.findById(id);
        if (obj.getUsuarioDestino() == null || obj.getUsuarioDestino().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar usuarioDestino.");
        }
        if (obj.getUsuarioDestino() != null) {
            obj.setUsuarioDestino(usuarioRepository.findById(obj.getUsuarioDestino().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe usuarioDestino con el ID indicado.")));
        }
        existente.setUsuarioDestino(obj.getUsuarioDestino());
        existente.setTitulo(obj.getTitulo());
        existente.setCuerpo(obj.getCuerpo());
        existente.setTipoNotificacion(obj.getTipoNotificacion());
        existente.setRutaNavegacion(obj.getRutaNavegacion());
        existente.setLeido(obj.getLeido());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        Notificacion existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<Notificacion> listarPorUsuarioDestino(Long idUsuarioDestino, Pageable pageable) {
        return repository.findByUsuarioDestino_IdUsuario(idUsuarioDestino, pageable);
    }

    private static final java.util.Set<Notificacion.TipoNotificacion> TIPOS_CON_ACCION = java.util.Set.of(
            Notificacion.TipoNotificacion.RETO_RECIBIDO,
            Notificacion.TipoNotificacion.DESIGNACION_ARBITRAL,
            Notificacion.TipoNotificacion.INSCRIPCION_TORNEO
    );

    @Transactional
    public Notificacion marcarComoLeida(Long userId, Long idNotificacion) {
        Notificacion n = this.findById(idNotificacion);
        if (n.getUsuarioDestino() == null || !userId.equals(n.getUsuarioDestino().getIdUsuario())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN, "No puedes modificar esta notificación.");
        }
        n.setLeido(true);
        return repository.save(n);
    }

    @Transactional
    public int marcarAvisosComoLeidos(Long userId) {
        var zonaLima = java.time.ZoneId.of("America/Lima");
        var ahora = java.time.LocalDateTime.now(zonaLima);
        var hace48Horas = ahora.minusHours(48);

        var lista = repository.findByUsuarioDestino_IdUsuario(userId, Pageable.unpaged()).getContent();
        int count = 0;

        for (Notificacion n : lista) {
            boolean esConAccion = TIPOS_CON_ACCION.contains(n.getTipoNotificacion());
            if (esConAccion) {
                continue;
            }

            boolean yaEstabaLeida = Boolean.TRUE.equals(n.getLeido());
            boolean esAntigua = n.getFechaCreacion() != null && n.getFechaCreacion().isBefore(hace48Horas);

            if (!yaEstabaLeida) {
                n.setLeido(true);
                repository.save(n);
                count++;
            }

            if (yaEstabaLeida && esAntigua) {
                repository.delete(n);
            }
        }
        return count;
    }


}
