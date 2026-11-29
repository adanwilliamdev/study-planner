package com.studyplanner.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class RequestRateLimitFilterTest {

    private MockHttpServletResponse chamar(RequestRateLimitFilter filtro, String ip, String uri) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", uri);
        req.setRemoteAddr(ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        filtro.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test
    void bloqueiaAposOLimiteEReabreNaProximaJanela() throws Exception {
        AtomicLong tempo = new AtomicLong(1_000);
        RequestRateLimitFilter filtro = new RequestRateLimitFilter(2, tempo::get);

        assertThat(chamar(filtro, "10.0.0.1", "/api/tarefas").getStatus()).isEqualTo(200);
        assertThat(chamar(filtro, "10.0.0.1", "/api/tarefas").getStatus()).isEqualTo(200);

        MockHttpServletResponse bloqueada = chamar(filtro, "10.0.0.1", "/api/tarefas");
        assertThat(bloqueada.getStatus()).isEqualTo(429);
        assertThat(bloqueada.getHeader("Retry-After")).isNotNull();
        assertThat(bloqueada.getContentAsString()).contains("Muitas requisições");

        // outro IP nao e afetado
        assertThat(chamar(filtro, "10.0.0.2", "/api/tarefas").getStatus()).isEqualTo(200);

        // nova janela libera o IP bloqueado
        tempo.addAndGet(RequestRateLimitFilter.JANELA_MS + 1);
        assertThat(chamar(filtro, "10.0.0.1", "/api/tarefas").getStatus()).isEqualTo(200);
    }

    @Test
    void healthCheckEFiltroDesligadoNaoSaoLimitados() throws Exception {
        RequestRateLimitFilter filtro = new RequestRateLimitFilter(1, () -> 1_000L);
        for (int i = 0; i < 5; i++) {
            assertThat(chamar(filtro, "10.0.0.1", "/actuator/health").getStatus()).isEqualTo(200);
        }

        RequestRateLimitFilter desligado = new RequestRateLimitFilter(0, () -> 1_000L);
        for (int i = 0; i < 5; i++) {
            assertThat(chamar(desligado, "10.0.0.1", "/api/tarefas").getStatus()).isEqualTo(200);
        }
    }
}
