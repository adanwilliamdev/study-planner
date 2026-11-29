package com.studyplanner.controller;

import com.studyplanner.dto.PaginaResponse;
import com.studyplanner.dto.TarefaRequest;
import com.studyplanner.dto.TarefaResponse;
import com.studyplanner.entity.Tarefa;
import com.studyplanner.service.TarefaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tarefas")
public class TarefaController {

    private final TarefaService service;

    public TarefaController(TarefaService service) {
        this.service = service;
    }

    @GetMapping
    public List<TarefaResponse> listar(Authentication auth) {
        return service.listar(auth.getName());
    }

    /** Busca paginada: status, prioridade, materiaId, q (titulo), vencimentoAte, ordenar=prazo|recentes. */
    @GetMapping("/busca")
    public PaginaResponse<TarefaResponse> buscar(
            @RequestParam(required = false) Tarefa.StatusTarefa status,
            @RequestParam(required = false) Tarefa.Prioridade prioridade,
            @RequestParam(required = false) Long materiaId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoAte,
            @RequestParam(defaultValue = "prazo") String ordenar,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho,
            Authentication auth) {
        return service.buscar(auth.getName(), status, prioridade, materiaId, q, vencimentoAte,
                ordenar, pagina, tamanho);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TarefaResponse criar(@Valid @RequestBody TarefaRequest req, Authentication auth) {
        return service.criar(req, auth.getName());
    }

    @PutMapping("/{id}")
    public TarefaResponse atualizar(@PathVariable Long id, @Valid @RequestBody TarefaRequest req,
                                    Authentication auth) {
        return service.atualizar(id, req, auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable Long id, Authentication auth) {
        service.deletar(id, auth.getName());
    }
}
