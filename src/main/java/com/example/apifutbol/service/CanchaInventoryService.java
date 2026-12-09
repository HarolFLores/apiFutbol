package com.example.apifutbol.service;

import com.example.apifutbol.entity.Cancha;
import com.example.apifutbol.entity.LocalDeportivo;
import com.example.apifutbol.repository.CanchaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Keeps the physical court rows aligned with the number configured on a venue. */
@Service
public class CanchaInventoryService {
    private final CanchaRepository canchaRepository;

    public CanchaInventoryService(CanchaRepository canchaRepository) {
        this.canchaRepository = canchaRepository;
    }

    @Transactional
    public void ensureConfiguredCourts(LocalDeportivo local) {
        if (local == null || local.getIdLocal() == null || local.getCantidadCanchas() == null) return;

        int desired = Math.max(0, local.getCantidadCanchas());
        List<Cancha> existing = canchaRepository.findByLocal_IdLocalOrderByIdCanchaAsc(local.getIdLocal());
        if (existing.size() >= desired) return;

        BigDecimal price = local.getPrecioDiurno() != null ? local.getPrecioDiurno()
                : local.getPrecioNocturno() != null ? local.getPrecioNocturno() : BigDecimal.ZERO;
        List<Cancha> missing = new ArrayList<>();
        for (int number = existing.size() + 1; number <= desired; number++) {
            missing.add(Cancha.builder()
                    .local(local)
                    .nombreCancha("Cancha " + number)
                    .modalidad(Cancha.Modalidad.FUTBOL_7)
                    .tipoSuperficie(Cancha.TipoSuperficie.SINTETICO)
                    .techada(false)
                    .precioBaseHora(price)
                    .estado(Cancha.Estado.DISPONIBLE)
                    .build());
        }
        canchaRepository.saveAll(missing);
    }
}
