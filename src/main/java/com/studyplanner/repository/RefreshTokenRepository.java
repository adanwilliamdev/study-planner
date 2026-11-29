package com.studyplanner.repository;

import com.studyplanner.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    @Query("SELECT r FROM RefreshToken r JOIN FETCH r.usuario WHERE r.tokenHash = :hash")
    Optional<RefreshToken> buscarPorHash(@Param("hash") String hash);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE RefreshToken r SET r.revogado = true WHERE r.usuario.id = :usuarioId AND r.revogado = false")
    int revogarTodosDoUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("DELETE FROM RefreshToken r WHERE r.expiraEm < :limite")
    int apagarExpiradosAntesDe(@Param("limite") LocalDateTime limite);
}
