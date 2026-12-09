package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Cancha;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.util.List;

public interface CanchaRepository extends JpaRepository<Cancha, Long> {
    Page<Cancha> findByLocal_IdLocal(Long idLocal, Pageable pageable);
    Page<Cancha> findByLocal_IdLocalOrderByIdCanchaAsc(Long idLocal, Pageable pageable);
    List<Cancha> findByLocal_IdLocalOrderByIdCanchaAsc(Long idLocal);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cancha c where c.idCancha = :id")
    Optional<Cancha> findByIdForUpdate(@Param("id") Long id);
}
