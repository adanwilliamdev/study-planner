package com.studyplanner.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Limite global de requisicoes por IP (janela fixa de 1 minuto). Valor 0 desliga o filtro.
 * Estado em memoria: com varias instancias, troque por Redis/Bucket4j ou limite no proxy reverso.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestRateLimitFilter extends OncePerRequestFilter {

    static final long JANELA_MS = 60_000;
    private static final int LIMITE_PARA_LIMPEZA = 10_000;

    private record Janela(long inicioMs, int contagem) {}

    private final ConcurrentHashMap<String, Janela> janelas = new ConcurrentHashMap<>();
    private final int limite;
    private final LongSupplier relogio;

    @Autowired
    public RequestRateLimitFilter(@Value("${app.rate-limit.requests-per-minute:0}") int limite) {
        this(limite, System::currentTimeMillis);
    }

    RequestRateLimitFilter(int limite, LongSupplier relogio) {
        this.limite = limite;
        this.relogio = relogio;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return limite <= 0 || uri.startsWith("/actuator/health") || uri.startsWith("/ws");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long agora = relogio.getAsLong();
        if (janelas.size() > LIMITE_PARA_LIMPEZA) {
            janelas.values().removeIf(j -> agora - j.inicioMs() >= JANELA_MS);
        }
        Janela j = janelas.merge(request.getRemoteAddr(), new Janela(agora, 1),
                (atual, novo) -> agora - atual.inicioMs() >= JANELA_MS
                        ? novo : new Janela(atual.inicioMs(), atual.contagem() + 1));

        if (j.contagem() > limite) {
            long restanteS = Math.max(1, (JANELA_MS - (agora - j.inicioMs()) + 999) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(restanteS));
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(
                    "{\"message\":\"Muitas requisições. Tente novamente em instantes.\",\"errors\":{}}");
            return;
        }
        chain.doFilter(request, response);
    }
}
