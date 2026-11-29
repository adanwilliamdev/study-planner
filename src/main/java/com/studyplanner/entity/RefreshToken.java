package com.studyplanner.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Refresh token opaco. Somente o hash SHA-256 e guardado; o valor bruto vai apenas ao cliente. */
@Entity
@Table(name = "refresh_tokens")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private LocalDateTime expiraEm;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    @Column(nullable = false)
    private boolean revogado;
}
