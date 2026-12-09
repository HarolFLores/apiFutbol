package com.example.apifutbol.controller;

import com.example.apifutbol.entity.LocalDeportivo;
import com.example.apifutbol.service.impl.LocalDeportivoServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.example.apifutbol.service.MediaStorageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import java.math.BigDecimal;

@RestController
@RequestMapping("/locales-deportivos")
@CrossOrigin(origins = "*")
public class LocalDeportivoController {

    public record VenueSettingsRequest(String nombreComercial, String direccion, String distrito,
            String googleMapsUrl, String ruc, Integer cantidadCanchas, Boolean futbol11Habilitado,
            BigDecimal precioDiurno, BigDecimal precioNocturno, BigDecimal precioDiurnoF11,
            BigDecimal precioNocturnoF11, String nombreCanchaVip, BigDecimal precioCanchaVip,
            String horarioAtencion, String yapeNumero, Boolean yapeActivo, String plinNumero,
            Boolean plinActivo, String titularMediosPago) {}

    public record VenueSettingsResponse(Long idLocal, String nombreComercial, String direccion,
            String distrito, String googleMapsUrl, String ruc, Integer cantidadCanchas,
            Boolean futbol11Habilitado, String fotoPortadaUrl, String horarioAtencion,
            BigDecimal precioDiurno, BigDecimal precioNocturno, BigDecimal precioDiurnoF11,
            BigDecimal precioNocturnoF11, String nombreCanchaVip, BigDecimal precioCanchaVip,
            String yapeNumero, String yapeQrUrl, Boolean yapeActivo, String plinNumero,
            String plinQrUrl, Boolean plinActivo,
            String titularMediosPago) {
        static VenueSettingsResponse from(LocalDeportivo venue) {
            return new VenueSettingsResponse(venue.getIdLocal(), venue.getNombreComercial(),
                    venue.getDireccion(), venue.getDistrito(), venue.getGoogleMapsUrl(), venue.getRuc(),
                    venue.getCantidadCanchas(), venue.getFutbol11Habilitado(), venue.getFotoPortadaUrl(),
                    venue.getHorarioAtencion(), venue.getPrecioDiurno(), venue.getPrecioNocturno(),
                    venue.getPrecioDiurnoF11(), venue.getPrecioNocturnoF11(), venue.getNombreCanchaVip(),
                    venue.getPrecioCanchaVip(), venue.getYapeNumero(), venue.getYapeQrUrl(), venue.getYapeActivo(),
                    venue.getPlinNumero(), venue.getPlinQrUrl(), venue.getPlinActivo(), venue.getTitularMediosPago());
        }
    }

    public record VenuePublicResponse(Long idLocal, String nombreComercial, String direccion,
            String distrito, String googleMapsUrl, String fotoPortadaUrl, Integer cantidadCanchas,
            Boolean futbol11Habilitado, BigDecimal precioDiurno, BigDecimal precioNocturno,
            BigDecimal precioDiurnoF11, BigDecimal precioNocturnoF11, String nombreCanchaVip,
            BigDecimal precioCanchaVip, String horarioAtencion, String telefonoContacto,
            String yapeQrUrl, Boolean yapeActivo, String plinQrUrl, Boolean plinActivo,
            Boolean tieneEstacionamiento, Boolean tieneDuchas, Boolean tieneKiosco,
            BigDecimal calificacionPromedio) {
        static VenuePublicResponse from(LocalDeportivo venue) {
            return new VenuePublicResponse(venue.getIdLocal(), venue.getNombreComercial(), venue.getDireccion(),
                    venue.getDistrito(), venue.getGoogleMapsUrl(), venue.getFotoPortadaUrl(), venue.getCantidadCanchas(),
                    venue.getFutbol11Habilitado(), venue.getPrecioDiurno(), venue.getPrecioNocturno(),
                    venue.getPrecioDiurnoF11(), venue.getPrecioNocturnoF11(), venue.getNombreCanchaVip(),
                    venue.getPrecioCanchaVip(), venue.getHorarioAtencion(), venue.getTelefonoContacto(),
                    venue.getYapeQrUrl(), venue.getYapeActivo(), venue.getPlinQrUrl(), venue.getPlinActivo(),
                    venue.getTieneEstacionamiento(), venue.getTieneDuchas(), venue.getTieneKiosco(),
                    venue.getCalificacionPromedio());
        }
    }

    @Autowired
    private LocalDeportivoServiceImpl service;

    @Autowired
    private MediaStorageService mediaStorage;

    @GetMapping("/me/ajustes")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<VenueSettingsResponse> getMySettings(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(VenueSettingsResponse.from(
                service.findOwnerVenue(Long.valueOf(jwt.getSubject()))));
    }

    @PutMapping("/me/ajustes")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<VenueSettingsResponse> updateMySettings(
            @AuthenticationPrincipal Jwt jwt, @RequestBody VenueSettingsRequest request) {
        LocalDeportivo updated = service.updateOwnerSettings(Long.valueOf(jwt.getSubject()),
                LocalDeportivo.builder().nombreComercial(request.nombreComercial()).direccion(request.direccion())
                        .distrito(request.distrito()).googleMapsUrl(request.googleMapsUrl()).ruc(request.ruc())
                        .cantidadCanchas(request.cantidadCanchas()).futbol11Habilitado(request.futbol11Habilitado())
                        .precioDiurno(request.precioDiurno()).precioNocturno(request.precioNocturno())
                        .precioDiurnoF11(request.precioDiurnoF11()).precioNocturnoF11(request.precioNocturnoF11())
                        .nombreCanchaVip(request.nombreCanchaVip()).precioCanchaVip(request.precioCanchaVip())
                        .horarioAtencion(request.horarioAtencion()).yapeNumero(request.yapeNumero())
                        .yapeActivo(request.yapeActivo()).plinNumero(request.plinNumero())
                        .plinActivo(request.plinActivo()).titularMediosPago(request.titularMediosPago()).build());
        return ResponseEntity.ok(VenueSettingsResponse.from(updated));
    }

    @PutMapping(value = "/me/ajustes/qr/{provider}", consumes = "multipart/form-data")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<VenueSettingsResponse> uploadPaymentQr(
            @AuthenticationPrincipal Jwt jwt, @PathVariable String provider, @RequestPart("file") MultipartFile file) {
        String normalized = provider.toUpperCase(java.util.Locale.ROOT);
        if (!normalized.equals("YAPE") && !normalized.equals("PLIN")) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El proveedor debe ser YAPE o PLIN.");
        }
        LocalDeportivo venue = service.findOwnerVenue(Long.valueOf(jwt.getSubject()));
        String key = mediaStorage.savePaymentQr(file);
        String url = "/api/media?path=" + key;
        if (normalized.equals("YAPE")) venue.setYapeQrUrl(url); else venue.setPlinQrUrl(url);
        return ResponseEntity.ok(VenueSettingsResponse.from(service.saveVenue(venue)));
    }

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<Void> deactivateMyVenue(@AuthenticationPrincipal Jwt jwt) {
        service.deactivateOwnerVenue(Long.valueOf(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<VenuePublicResponse>> findAll(
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.findAll(pageable).map(VenuePublicResponse::from));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VenuePublicResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(VenuePublicResponse.from(service.findPublicById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<LocalDeportivo> create(@AuthenticationPrincipal Jwt jwt, @RequestBody LocalDeportivo obj) {
        Long ownerId = Long.valueOf(jwt.getSubject());
        if (obj.getPropietario() != null && obj.getPropietario().getIdUsuario() != null
                && !ownerId.equals(obj.getPropietario().getIdUsuario())) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes registrar una sede para otra cuenta.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createForOwner(ownerId, obj));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<LocalDeportivo> update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @RequestBody LocalDeportivo obj) {
        return ResponseEntity.ok(service.updateOwnedVenue(Long.valueOf(jwt.getSubject()), id, obj));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN_CANCHA')")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.deactivateOwnedVenue(Long.valueOf(jwt.getSubject()), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propietario/{idPropietario}")
    @PreAuthorize("hasRole('ADMIN_CANCHA')")
    public ResponseEntity<Page<LocalDeportivo>> listarPorPropietario(
            @AuthenticationPrincipal Jwt jwt, @PathVariable Long idPropietario,
            @RequestParam(value = "offset", defaultValue = "0") int pageNumber,
            @RequestParam(value = "limit", defaultValue = "10") int pageSize) {
        if (!Long.valueOf(jwt.getSubject()).equals(idPropietario)) {
            throw new org.springframework.security.access.AccessDeniedException("No puedes consultar sedes de otra cuenta.");
        }
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        return ResponseEntity.ok(service.listarPorPropietario(idPropietario, pageable));
    }
}
