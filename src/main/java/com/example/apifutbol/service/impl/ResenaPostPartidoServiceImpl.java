package com.example.apifutbol.service.impl;

import com.example.apifutbol.entity.ResenaPostPartido;
import com.example.apifutbol.repository.ResenaPostPartidoRepository;
import com.example.apifutbol.repository.CanchaRepository;
import com.example.apifutbol.repository.EquipoRepository;
import com.example.apifutbol.repository.PartidoRepository;
import com.example.apifutbol.repository.PerfilArbitroRepository;
import com.example.apifutbol.repository.UsuarioRepository;
import com.example.apifutbol.service.ResenaPostPartidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ResenaPostPartidoServiceImpl implements ResenaPostPartidoService {

    @Autowired
    private ResenaPostPartidoRepository repository;

    @Autowired
    private CanchaRepository canchaRepository;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private PartidoRepository partidoRepository;

    @Autowired
    private PerfilArbitroRepository perfilArbitroRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public ResenaPostPartido findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("ResenaPostPartido no encontrado."));
    }

    @Transactional
    @Override
    public ResenaPostPartido create(ResenaPostPartido obj) {
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getEvaluador() == null || obj.getEvaluador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar evaluador.");
        }
        if (obj.getEvaluador() != null) {
            obj.setEvaluador(usuarioRepository.findById(obj.getEvaluador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe evaluador con el ID indicado.")));
        }
        if (obj.getArbitroEvaluado() != null) {
            obj.setArbitroEvaluado(perfilArbitroRepository.findById(obj.getArbitroEvaluado().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitroEvaluado con el ID indicado.")));
        }
        if (obj.getCanchaEvaluada() != null) {
            obj.setCanchaEvaluada(canchaRepository.findById(obj.getCanchaEvaluada().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe canchaEvaluada con el ID indicado.")));
        }
        if (obj.getEquipoRivalEvaluado() != null) {
            obj.setEquipoRivalEvaluado(equipoRepository.findById(obj.getEquipoRivalEvaluado().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipoRivalEvaluado con el ID indicado.")));
        }
        obj.setIdResena(null);
        obj.setFechaResena(java.time.LocalDateTime.now());
        return repository.save(obj);
    }

    @Transactional
    @Override
    public ResenaPostPartido update(Long id, ResenaPostPartido obj) {
        ResenaPostPartido existente = this.findById(id);
        if (obj.getPartido() == null || obj.getPartido().getIdPartido() == null) {
            throw new IllegalArgumentException("Debe indicar partido.");
        }
        if (obj.getPartido() != null) {
            obj.setPartido(partidoRepository.findById(obj.getPartido().getIdPartido())
                    .orElseThrow(() -> new IllegalArgumentException("No existe partido con el ID indicado.")));
        }
        if (obj.getEvaluador() == null || obj.getEvaluador().getIdUsuario() == null) {
            throw new IllegalArgumentException("Debe indicar evaluador.");
        }
        if (obj.getEvaluador() != null) {
            obj.setEvaluador(usuarioRepository.findById(obj.getEvaluador().getIdUsuario())
                    .orElseThrow(() -> new IllegalArgumentException("No existe evaluador con el ID indicado.")));
        }
        if (obj.getArbitroEvaluado() != null) {
            obj.setArbitroEvaluado(perfilArbitroRepository.findById(obj.getArbitroEvaluado().getIdArbitro())
                    .orElseThrow(() -> new IllegalArgumentException("No existe arbitroEvaluado con el ID indicado.")));
        }
        if (obj.getCanchaEvaluada() != null) {
            obj.setCanchaEvaluada(canchaRepository.findById(obj.getCanchaEvaluada().getIdCancha())
                    .orElseThrow(() -> new IllegalArgumentException("No existe canchaEvaluada con el ID indicado.")));
        }
        if (obj.getEquipoRivalEvaluado() != null) {
            obj.setEquipoRivalEvaluado(equipoRepository.findById(obj.getEquipoRivalEvaluado().getIdEquipo())
                    .orElseThrow(() -> new IllegalArgumentException("No existe equipoRivalEvaluado con el ID indicado.")));
        }
        existente.setPartido(obj.getPartido());
        existente.setEvaluador(obj.getEvaluador());
        existente.setArbitroEvaluado(obj.getArbitroEvaluado());
        existente.setCanchaEvaluada(obj.getCanchaEvaluada());
        existente.setEquipoRivalEvaluado(obj.getEquipoRivalEvaluado());
        existente.setPuntuacion(obj.getPuntuacion());
        existente.setComentario(obj.getComentario());
        return repository.save(existente);
    }

    @Transactional
    @Override
    public void delete(Long id) {
        ResenaPostPartido existente = this.findById(id);
        repository.delete(existente);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> listarPorPartido(Long idPartido, Pageable pageable) {
        return repository.findByPartido_IdPartido(idPartido, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> listarPorEvaluador(Long idEvaluador, Pageable pageable) {
        return repository.findByEvaluador_IdUsuario(idEvaluador, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> listarPorArbitroEvaluado(Long idArbitroEvaluado, Pageable pageable) {
        return repository.findByArbitroEvaluado_IdArbitro(idArbitroEvaluado, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> listarPorCanchaEvaluada(Long idCanchaEvaluada, Pageable pageable) {
        return repository.findByCanchaEvaluada_IdCancha(idCanchaEvaluada, pageable);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ResenaPostPartido> listarPorEquipoRivalEvaluado(Long idEquipoRivalEvaluado, Pageable pageable) {
        return repository.findByEquipoRivalEvaluado_IdEquipo(idEquipoRivalEvaluado, pageable);
    }

    @Transactional
    public ResenaPostPartido calificarArbitro(Long evaluadorId, Long idPartido, Long idArbitro, Byte puntuacion, String comentario) {
        if (idPartido == null || idArbitro == null || puntuacion == null || puntuacion < 1 || puntuacion > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica partido, árbitro y una puntuación de 1 a 5 estrellas.");
        }
        var partido = partidoRepository.findById(idPartido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Partido no encontrado."));
        var evaluador = usuarioRepository.findById(evaluadorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no válido."));
        var arbitro = perfilArbitroRepository.findById(idArbitro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Árbitro no encontrado."));

        boolean yaCalifico = repository.findByPartido_IdPartido(idPartido, Pageable.unpaged()).getContent().stream()
                .anyMatch(r -> r.getEvaluador() != null && evaluadorId.equals(r.getEvaluador().getIdUsuario())
                        && r.getArbitroEvaluado() != null && idArbitro.equals(r.getArbitroEvaluado().getIdArbitro()));
        if (yaCalifico) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya calificaste a este árbitro en este partido.");
        }

        ResenaPostPartido saved = repository.save(ResenaPostPartido.builder()
                .partido(partido)
                .evaluador(evaluador)
                .arbitroEvaluado(arbitro)
                .puntuacion(puntuacion)
                .comentario(comentario == null || comentario.isBlank() ? null : comentario.trim())
                .fechaResena(java.time.LocalDateTime.now(java.time.ZoneId.of("America/Lima")))
                .build());

        // Recalcular promedio real del árbitro
        var todas = repository.findByArbitroEvaluado_IdArbitro(idArbitro, Pageable.unpaged()).getContent();
        if (!todas.isEmpty()) {
            BigDecimal suma = BigDecimal.ZERO;
            for (ResenaPostPartido r : todas) {
                suma = suma.add(BigDecimal.valueOf(r.getPuntuacion()));
            }
            BigDecimal promedio = suma.divide(BigDecimal.valueOf(todas.size()), 2, RoundingMode.HALF_UP);
            arbitro.setCalificacionPromedio(promedio);
            perfilArbitroRepository.save(arbitro);
        }
        return saved;
    }
}
