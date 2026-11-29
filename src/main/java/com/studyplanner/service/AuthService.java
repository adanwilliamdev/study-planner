package com.studyplanner.service;

import com.studyplanner.dto.AuthResponse;
import com.studyplanner.dto.LoginRequest;
import com.studyplanner.dto.RegisterRequest;
import com.studyplanner.entity.Usuario;
import com.studyplanner.exception.RegraDeNegocioException;
import com.studyplanner.repository.UsuarioRepository;
import com.studyplanner.security.JwtTokenProvider;
import com.studyplanner.security.LoginRateLimiter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UsuarioAtualService usuarioAtual;
    private final LoginRateLimiter rateLimiter;
    private final RefreshTokenService refreshTokens;

    public AuthService(AuthenticationManager authenticationManager, UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider,
                       UsuarioAtualService usuarioAtual, LoginRateLimiter rateLimiter,
                       RefreshTokenService refreshTokens) {
        this.authenticationManager = authenticationManager;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.usuarioAtual = usuarioAtual;
        this.rateLimiter = rateLimiter;
        this.refreshTokens = refreshTokens;
    }

    public AuthResponse login(LoginRequest req, String ip) {
        String chave = ip + "|" + req.email().trim().toLowerCase();
        rateLimiter.verificar(chave);
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.email().trim(), req.senha()));
        } catch (AuthenticationException ex) {
            rateLimiter.registrarFalha(chave);
            throw ex;
        }
        rateLimiter.registrarSucesso(chave);
        Usuario usuario = usuarioAtual.obter(auth.getName());
        return AuthResponse.bearer(tokenProvider.generateToken(auth), refreshTokens.emitir(usuario),
                usuario.getNome(), usuario.getEmail());
    }

    /** Troca um refresh token valido por um novo par (access + refresh). */
    public AuthResponse renovar(String refreshToken) {
        RefreshTokenService.Rotacao r = refreshTokens.rotacionar(refreshToken);
        Usuario u = r.usuario();
        return AuthResponse.bearer(tokenProvider.generateToken(u.getEmail(), u.getRoles()), r.refreshToken(),
                u.getNome(), u.getEmail());
    }

    public void sair(String refreshToken) {
        refreshTokens.revogar(refreshToken);
    }

    public void registrar(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new RegraDeNegocioException("E-mail já cadastrado", HttpStatus.CONFLICT);
        }
        Usuario u = Usuario.builder()
                .nome(req.nome().trim())
                .email(email)
                .senha(passwordEncoder.encode(req.senha()))
                .roles(Set.of("ROLE_USER"))
                .build();
        try {
            usuarioRepository.save(u);
        } catch (DataIntegrityViolationException ex) { // corrida entre dois cadastros simultaneos
            throw new RegraDeNegocioException("E-mail já cadastrado", HttpStatus.CONFLICT);
        }
    }
}
