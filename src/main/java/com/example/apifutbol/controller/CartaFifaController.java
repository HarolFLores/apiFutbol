package com.example.apifutbol.controller;

import com.example.apifutbol.entity.CartaFifa;
import com.example.apifutbol.service.impl.CartaFifaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.example.apifutbol.auth.AuthDtos;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cartas-fifa")
@CrossOrigin(origins = "*")
public class CartaFifaController {

    @Autowired
    private CartaFifaServiceImpl service;

    @GetMapping
    public ResponseEntity<Page<CartaFifa>> findAll(
            @RequestParam(value = "offset", required = false, defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", required = false, defaultValue = "10") int pageSize
    ) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CartaFifa> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<CartaFifa> findByUsuarioId(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(service.findByUsuarioId(idUsuario));
    }

    /** Adaptador de lectura para la ficha que consume la app móvil. */
    @GetMapping("/mobile/usuario/{idUsuario}")
    public ResponseEntity<AuthDtos.ApiResponse<MobilePlayerCard>> findMobileCard(@PathVariable Long idUsuario) {
        CartaFifa card = service.findByUsuarioId(idUsuario);
        var user = card.getUsuario();
        var data = new MobilePlayerCard(user.getIdUsuario(),
                (user.getNombres() == null ? "" : user.getNombres())
                        + (user.getApellidos() == null ? "" : " " + user.getApellidos()),
                user.getFotoPerfil(), user.getPerfilJugador() == null ? null
                        : user.getPerfilJugador().getPosicionPrincipal().name(),
                card.getMediaOvr(), new MobileCardStats(card.getRitmoPac(), card.getTiroSho(),
                        card.getPasePas(), card.getRegateDri(), card.getDefensaDef(), card.getFisicoPhy()),
                new MobileCardPerformance(user.getPerfilJugador() == null ? 0
                        : user.getPerfilJugador().getPartidosJugados(),
                        user.getPerfilJugador() == null ? 0 : user.getPerfilJugador().getGolesTotales(),
                        user.getPerfilJugador() == null ? 0 : user.getPerfilJugador().getAsistenciasTotales()));
        return ResponseEntity.ok(new AuthDtos.ApiResponse<>(true, "Ficha cargada.", data));
    }

    public record MobilePlayerCard(Long id, String nombre, String foto, String posicion, Integer rating,
                                   MobileCardStats stats, MobileCardPerformance performance) {}
    public record MobileCardStats(Integer PAC, Integer SHO, Integer PAS, Integer DRI, Integer DEF, Integer PHY) {}
    public record MobileCardPerformance(Integer partidosJugados, Integer goles, Integer asistencias) {}

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<CartaFifa> create(@RequestBody CartaFifa obj) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<CartaFifa> update(@PathVariable Long id, @RequestBody CartaFifa obj) {
        return ResponseEntity.ok(service.update(id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
