package com.studyplanner.service;

import com.studyplanner.dto.PaginaResponse;
import com.studyplanner.dto.TarefaRequest;
import com.studyplanner.dto.TarefaResponse;
import com.studyplanner.entity.Materia;
import com.studyplanner.entity.Tarefa;
import com.studyplanner.entity.Usuario;
import com.studyplanner.exception.RecursoNaoEncontradoException;
import com.studyplanner.repository.MateriaRepository;
import com.studyplanner.repository.TarefaRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class TarefaService {

    private final TarefaRepository tarefaRepository;
    private final MateriaRepository materiaRepository;
    private final UsuarioAtualService usuarioAtual;

    public TarefaService(TarefaRepository tarefaRepository, MateriaRepository materiaRepository,
                         UsuarioAtualService usuarioAtual) {
        this.tarefaRepository = tarefaRepository;
        this.materiaRepository = materiaRepository;
        this.usuarioAtual = usuarioAtual;
    }

    private Materia materiaDoUsuario(Long materiaId, Long usuarioId) {
        if (materiaId == null) return null;
        return materiaRepository.findByIdAndUsuarioId(materiaId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Matéria não encontrada"));
    }

    @Transactional(readOnly = true)
    public List<TarefaResponse> listar(String email) {
        // abertas primeiro, depois por prazo (sem prazo por ultimo)
        Comparator<Tarefa> ordem = Comparator
                .comparing((Tarefa t) -> t.getStatus() == Tarefa.StatusTarefa.CONCLUIDO)
                .thenComparing(Tarefa::getDataEntrega, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Tarefa::getId);
        return tarefaRepository.findByUsuarioId(usuarioAtual.obter(email).getId()).stream()
                .sorted(ordem).map(TarefaResponse::de).toList();
    }

    /** Busca paginada com filtros opcionais; sempre restrita as tarefas do usuario. */
    @Transactional(readOnly = true)
    public PaginaResponse<TarefaResponse> buscar(String email, Tarefa.StatusTarefa status,
                                                 Tarefa.Prioridade prioridade, Long materiaId, String q,
                                                 LocalDate vencimentoAte, String ordenar, int pagina, int tamanho) {
        Long usuarioId = usuarioAtual.obter(email).getId();
        Specification<Tarefa> spec = (root, query, cb) -> {
            // evita N+1 na materia, exceto na consulta de contagem da paginacao
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("materia", JoinType.LEFT);
            }
            List<Predicate> filtros = new ArrayList<>();
            filtros.add(cb.equal(root.get("usuario").get("id"), usuarioId));
            if (status != null) filtros.add(cb.equal(root.get("status"), status));
            if (prioridade != null) filtros.add(cb.equal(root.get("prioridade"), prioridade));
            if (materiaId != null) filtros.add(cb.equal(root.get("materia").get("id"), materiaId));
            if (vencimentoAte != null) {
                filtros.add(cb.lessThanOrEqualTo(root.<LocalDate>get("dataEntrega"), vencimentoAte));
            }
            if (q != null && !q.isBlank()) {
                String termo = "%" + q.trim().toLowerCase()
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                filtros.add(cb.like(cb.lower(root.<String>get("titulo")), termo, '\\'));
            }
            return cb.and(filtros.toArray(new Predicate[0]));
        };
        Sort ordem = "recentes".equalsIgnoreCase(ordenar)
                ? Sort.by(Sort.Direction.DESC, "id")
                : Sort.by(Sort.Direction.ASC, "dataEntrega").and(Sort.by(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanho, 1), 100), ordem);
        return PaginaResponse.de(tarefaRepository.findAll(spec, pageable), TarefaResponse::de);
    }

    @Transactional
    public TarefaResponse criar(TarefaRequest req, String email) {
        Usuario u = usuarioAtual.obter(email);
        Tarefa t = Tarefa.builder().usuario(u).build();
        aplicar(t, req, u.getId());
        return TarefaResponse.de(tarefaRepository.save(t));
    }

    @Transactional
    public TarefaResponse atualizar(Long id, TarefaRequest req, String email) {
        Usuario u = usuarioAtual.obter(email);
        Tarefa t = tarefaRepository.findByIdAndUsuarioId(id, u.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tarefa não encontrada"));
        Tarefa.StatusTarefa anterior = t.getStatus();
        java.time.LocalDate prazoAnterior = t.getDataEntrega();
        aplicar(t, req, u.getId());
        // novo prazo ou reabertura: permite avisar novamente
        if (!java.util.Objects.equals(prazoAnterior, t.getDataEntrega()) || anterior != t.getStatus()) {
            t.setUltimaNotificacao(null);
        }
        return TarefaResponse.de(tarefaRepository.save(t));
    }

    @Transactional
    public void deletar(Long id, String email) {
        Tarefa t = tarefaRepository.findByIdAndUsuarioId(id, usuarioAtual.obter(email).getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tarefa não encontrada"));
        tarefaRepository.delete(t);
    }

    private void aplicar(Tarefa t, TarefaRequest req, Long usuarioId) {
        t.setTitulo(req.titulo().trim());
        t.setDescricao(req.descricao() == null || req.descricao().isBlank() ? null : req.descricao().trim());
        t.setDataEntrega(req.dataEntrega());
        t.setPrioridade(req.prioridade() != null ? req.prioridade() : Tarefa.Prioridade.MEDIA);
        Tarefa.StatusTarefa anterior = t.getStatus();
        t.setStatus(req.status() != null ? req.status() : Tarefa.StatusTarefa.A_FAZER);
        if (t.getStatus() == Tarefa.StatusTarefa.CONCLUIDO) {
            if (anterior != Tarefa.StatusTarefa.CONCLUIDO || t.getConcluidaEm() == null) {
                t.setConcluidaEm(java.time.LocalDate.now());
            }
        } else {
            t.setConcluidaEm(null);
        }
        t.setMateria(materiaDoUsuario(req.materiaId(), usuarioId));
    }
}
