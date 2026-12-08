package com.studyplanner.ui;

import com.studyplanner.dto.MateriaResponse;
import com.studyplanner.dto.TarefaRequest;
import com.studyplanner.dto.TarefaResponse;
import com.studyplanner.entity.Tarefa;
import com.studyplanner.service.MateriaService;
import com.studyplanner.service.TarefaService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "tarefas", layout = MainLayout.class)
@PageTitle("Tarefas | Study Planner")
@PermitAll
public class TarefasView extends Div {

    private final TarefaService service;
    private final String email;
    private final Div lista = new Div();
    private final Tabs filtro = new Tabs(new Tab("Abertas"), new Tab("Concluídas"), new Tab("Todas"));

    public TarefasView(TarefaService service, MateriaService materias, AuthenticationContext ctx) {
        this.service = service;
        this.email = Sessao.email(ctx);
        addClassName("pagina");

        TextField titulo = new TextField();
        titulo.setPlaceholder("O que precisa ser feito?");
        titulo.setMaxLength(150);
        titulo.addClassName("grande");
        ComboBox<MateriaResponse> materia = new ComboBox<>();
        materia.setPlaceholder("Matéria");
        materia.setItems(materias.listar(email));
        materia.setItemLabelGenerator(MateriaResponse::nome);
        materia.setClearButtonVisible(true);
        DatePicker prazo = new DatePicker();
        prazo.setPlaceholder("Prazo");
        Select<Tarefa.Prioridade> prio = new Select<>();
        prio.setItems(Tarefa.Prioridade.values());
        prio.setValue(Tarefa.Prioridade.MEDIA);
        prio.setItemLabelGenerator(p -> switch (p) { case ALTA -> "Alta"; case MEDIA -> "Média"; case BAIXA -> "Baixa"; });
        Button adicionar = new Button("Adicionar", VaadinIcon.PLUS.create(), e -> {
            try {
                service.criar(new TarefaRequest(titulo.getValue(), null, prazo.getValue(), prio.getValue(),
                        Tarefa.StatusTarefa.A_FAZER, materia.getValue() == null ? null : materia.getValue().id()), email);
                titulo.clear();
                prazo.clear();
                atualizar();
            } catch (Exception ex) {
                Sessao.erro(ex);
            }
        });
        adicionar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        adicionar.addClickShortcut(com.vaadin.flow.component.Key.ENTER);
        Div form = new Div(titulo, materia, prazo, prio, adicionar);
        form.addClassName("form-linha");

        filtro.addSelectedChangeListener(e -> atualizar());
        lista.addClassName("tarefas");
        add(new H2("Tarefas"), form, filtro, lista);
        atualizar();
    }

    private void atualizar() {
        int aba = filtro.getSelectedIndex();
        List<TarefaResponse> itens = service.listar(email).stream().filter(t -> switch (aba) {
            case 0 -> t.status() != Tarefa.StatusTarefa.CONCLUIDO;
            case 1 -> t.status() == Tarefa.StatusTarefa.CONCLUIDO;
            default -> true;
        }).toList();
        lista.removeAll();
        if (itens.isEmpty()) lista.add(new Span("Nada por aqui."));
        itens.forEach(t -> lista.add(linha(t)));
    }

    private Div linha(TarefaResponse t) {
        boolean feita = t.status() == Tarefa.StatusTarefa.CONCLUIDO;
        Checkbox ok = new Checkbox(feita);
        ok.addValueChangeListener(e -> {
            try {
                service.atualizar(t.id(), new TarefaRequest(t.titulo(), t.descricao(), t.dataEntrega(), t.prioridade(),
                        e.getValue() ? Tarefa.StatusTarefa.CONCLUIDO : Tarefa.StatusTarefa.A_FAZER,
                        t.materia() == null ? null : t.materia().id()), email);
                atualizar();
            } catch (Exception ex) {
                Sessao.erro(ex);
            }
        });
        Span texto = new Span(t.titulo());
        texto.addClassName("titulo");
        Div meta = new Div();
        meta.addClassName("meta");
        if (t.materia() != null) {
            Span chip = new Span(t.materia().nome());
            chip.addClassName("chip");
            chip.getStyle().set("--cor", t.materia().cor());
            meta.add(chip);
        }
        if (t.dataEntrega() != null) {
            Span data = new Span(t.dataEntrega().format(DateTimeFormatter.ofPattern("dd/MM")));
            if (!feita && t.dataEntrega().isBefore(LocalDate.now())) data.addClassName("atrasada");
            meta.add(data);
        }
        Button apagar = new Button(VaadinIcon.TRASH.create(), e -> { service.deletar(t.id(), email); atualizar(); });
        apagar.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
        apagar.getElement().setAttribute("aria-label", "Excluir tarefa");
        Div d = new Div(ok, new Div(texto, meta), apagar);
        d.addClassNames("tarefa", "prio-" + t.prioridade().name().toLowerCase(), feita ? "feita" : "");
        return d;
    }
}
