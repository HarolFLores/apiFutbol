package com.example.apifutbol.repository;

import com.example.apifutbol.entity.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    interface EquipoPlayerCandidate {
        Long getIdUsuario();
        String getNombre();
        String getFoto();
    }

    @Query("SELECT DISTINCT u.idUsuario AS idUsuario, CONCAT(u.nombres, ' ', u.apellidos) AS nombre, " +
            "u.fotoPerfil AS foto " +
            "FROM Usuario u JOIN u.usuarioRoles ur JOIN ur.rol r LEFT JOIN u.perfilJugador p " +
            "WHERE r.nombre IN ('JUGADOR_LIBRE','JUGADOR_CON_EQUIPO') AND u.idUsuario <> :excludeId " +
            "AND u.estado = com.example.apifutbol.entity.Usuario.EstadoUsuario.ACTIVO " +
            "AND (:search IS NULL OR LOWER(CONCAT(u.nombres, ' ', u.apellidos)) LIKE LOWER(CONCAT('%', :search, '%'))) ")
    List<EquipoPlayerCandidate> searchPlayersForTeam(@Param("search") String search, @Param("excludeId") Long excludeId);
    Optional<Usuario> findByEmail(String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<Usuario> findByEmailForLogin(@Param("email") String email);
    Optional<Usuario> findByTokenRecuperacion(String tokenRecuperacion);
    boolean existsByEmail(String email);
    boolean existsByDni (String dni);
    @Query("SELECT u FROM Usuario u WHERE :search IS NULL OR " +
            "LOWER(u.nombres) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Usuario> findAllWithSearch(@Param("search") String search, Pageable pageable);
}
