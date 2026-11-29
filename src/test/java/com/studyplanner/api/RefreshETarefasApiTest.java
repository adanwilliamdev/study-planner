package com.studyplanner.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Refresh token (rotacao, reuso, logout) e busca paginada de tarefas. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class RefreshETarefasApiTest {

    private static final String SENHA = "senha123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String novoEmail() { return "user-" + UUID.randomUUID() + "@teste.com"; }

    private String corpo(String... paresChaveValor) throws Exception {
        var no = json.createObjectNode();
        for (int i = 0; i < paresChaveValor.length; i += 2) {
            no.put(paresChaveValor[i], paresChaveValor[i + 1]);
        }
        return json.writeValueAsString(no);
    }

    /** Cadastra e autentica; devolve o corpo da resposta de login (token + refreshToken). */
    private JsonNode registrarELogar(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("nome", "Teste", "email", email, "senha", SENHA)))
                .andExpect(status().isCreated());
        String resposta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("email", email, "senha", SENHA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(resposta);
    }

    private org.springframework.test.web.servlet.ResultActions renovar(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content(corpo("refreshToken", refreshToken)));
    }

    private void criarTarefa(String token, String titulo, String prioridade) throws Exception {
        mvc.perform(post("/api/tarefas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("titulo", titulo, "prioridade", prioridade)))
                .andExpect(status().isCreated());
    }

    @Test
    void refreshRotacionaETokenReutilizadoRevogaTodasAsSessoes() throws Exception {
        JsonNode login = registrarELogar(novoEmail());
        String r1 = login.get("refreshToken").asText();
        assertThat(r1).isNotBlank();

        String resposta = renovar(r1).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String r2 = json.readTree(resposta).get("refreshToken").asText();
        assertThat(r2).isNotEqualTo(r1);

        // reapresentar o token antigo e sinal de vazamento: 401 e a sessao inteira cai
        renovar(r1).andExpect(status().isUnauthorized());
        renovar(r2).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevogaORefreshToken() throws Exception {
        String refresh = registrarELogar(novoEmail()).get("refreshToken").asText();

        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("refreshToken", refresh)))
                .andExpect(status().isNoContent());
        renovar(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshInvalidoOuVazioEhRejeitado() throws Exception {
        renovar("token-que-nao-existe").andExpect(status().isUnauthorized());
        renovar("").andExpect(status().isBadRequest());
    }

    @Test
    void buscaDeTarefasPaginaFiltraEIsolaPorUsuario() throws Exception {
        String tokenA = registrarELogar(novoEmail()).get("token").asText();
        String tokenB = registrarELogar(novoEmail()).get("token").asText();
        criarTarefa(tokenA, "Ler capítulo 1", "ALTA");
        criarTarefa(tokenA, "Resolver lista", "MEDIA");
        criarTarefa(tokenA, "Ler artigo", "MEDIA");
        criarTarefa(tokenB, "Tarefa de outro usuário", "ALTA");
        String authA = "Bearer " + tokenA;

        mvc.perform(get("/api/tarefas/busca").param("tamanho", "2").header("Authorization", authA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andExpect(jsonPath("$.totalItens").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2));

        mvc.perform(get("/api/tarefas/busca").param("q", "ler").header("Authorization", authA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(2));

        mvc.perform(get("/api/tarefas/busca").param("prioridade", "ALTA").header("Authorization", authA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1));

        mvc.perform(get("/api/tarefas/busca").param("prioridade", "INEXISTENTE").header("Authorization", authA))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/tarefas/busca").header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItens").value(1));

        mvc.perform(get("/api/tarefas/busca")).andExpect(status().isUnauthorized());
    }
}
