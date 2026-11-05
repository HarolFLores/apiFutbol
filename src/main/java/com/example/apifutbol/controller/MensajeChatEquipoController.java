package com.example.apifutbol.controller;

import com.example.apifutbol.entity.MensajeChatEquipo;
import com.example.apifutbol.service.impl.MensajeChatEquipoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mensajes-chat")
@CrossOrigin(origins = "*")

public class MensajeChatEquipoController {
    @Autowired
    private MensajeChatEquipoServiceImpl service;

    @GetMapping("/equipo/{idEquipo}")
    public ResponseEntity<Page<MensajeChatEquipo>> listarPorEquipo(
            @PathVariable Long idEquipo,
            @RequestParam(value = "offset", required = false, defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", required = false, defaultValue = "20") int pageSize
    ) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarMensajesPorEquipo(idEquipo, pageable));
    }

    @PostMapping
    public ResponseEntity<MensajeChatEquipo> enviarMensaje(@RequestBody MensajeChatEquipo mensaje) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.enviarMensaje(mensaje));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMensaje(@PathVariable Long id) {
        service.eliminarMensaje(id);
        return ResponseEntity.noContent().build();
    }
}
