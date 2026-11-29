package com.studyplanner.service;

import com.studyplanner.entity.RefreshToken;
import com.studyplanner.entity.Usuario;
import com.studyplanner.exception.RegraDeNegocioException;
import com.studyplanner.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Refresh tokens com rotacao: cada uso troca o token por um novo. Reapresentar um token ja usado
 * indica roubo/vazamento, entao todas as sessoes do usuario sao revogadas.
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    public record Rotacao(Usuario usuario, String refreshToken) {}

    private final RefreshTokenRepository repository;
    private final long expiracaoMs;

    public RefreshTokenService(RefreshTokenRepository repository,
                               @Value("${app.jwt.refresh-expiration-ms:604800000}") long expiracaoMs) {
        this.repository = repository;
        this.expiracaoMs = expiracaoMs;
    }

    @Transactional
    public String emitir(Usuario usuario) {
        String bruto = gerar();
        LocalDateTime agora = LocalDateTime.now();
        repository.save(RefreshToken.builder()
                .tokenHash(hash(bruto))
                .usuario(usuario)
                .criadoEm(agora)
                .expiraEm(agora.plusNanos(expiracaoMs * 1_000_000L))
                .revogado(false)
                .build());
        return bruto;
    }

    /** noRollbackFor: a revogacao em massa por reuso precisa persistir mesmo com a excecao 401. */
    @Transactional(noRollbackFor = RegraDeNegocioException.class)
    public Rotacao rotacionar(String bruto) {
        RefreshToken atual = repository.buscarPorHash(hash(bruto)).orElseThrow(this::invalido);
        if (atual.isRevogado()) {
            repository.revogarTodosDoUsuario(atual.getUsuario().getId());
            throw invalido();
        }
        if (atual.getExpiraEm().isBefore(LocalDateTime.now())) {
            throw invalido();
        }
        atual.setRevogado(true);
        Usuario usuario = atual.getUsuario();
        return new Rotacao(usuario, emitir(usuario));
    }

    /** Logout idempotente: token desconhecido nao e erro. */
    @Transactional
    public void revogar(String bruto) {
        repository.buscarPorHash(hash(bruto)).ifPresent(r -> r.setRevogado(true));
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void limparExpirados() {
        repository.apagarExpiradosAntesDe(LocalDateTime.now().minusDays(1));
    }

    private RegraDeNegocioException invalido() {
        return new RegraDeNegocioException("Refresh token inválido ou expirado", HttpStatus.UNAUTHORIZED);
    }

    private static String gerar() {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
