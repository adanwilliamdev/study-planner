package com.studyplanner.ui;

import com.studyplanner.dto.MateriaRequest;
import com.studyplanner.dto.MateriaResponse;
import com.studyplanner.service.MateriaService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

import java.util.LinkedHashMap;
import java.util.Map;

@Route(value = "materias", layout = MainLayout.class)
@PageTitle("Matérias | Study Planner")
@PermitAll
public class MateriasView extends Div {

    private static final Map<String, String> CORES = new LinkedHashMap<>();
    static {
        CORES.put("Azul", "#2563eb"); CORES.put("Verde", "#15803d"); CORES.put("Âmbar", "#d97706");
        CORES.put("Rosa", "#db2777"); CORES.put("Roxo", "#7c3aed"); CORES.put("Turquesa", "#0f766e");
    }

    private final MateriaService service;
    private final String email;
    private final Div lista = new Div();

    public MateriasView(MateriaService service, AuthenticationContext ctx) {
        this.service = service;
        this.email = Sessao.email(ctx);
        addClassName("pagina");
        TextField nome = new TextField();
        nome.setPlaceholder("Nome da matéria");
        Select<String> cor = new Select<>();
        cor.setItems(CORES.keySet());
        cor.setValue("Azul");
        IntegerField carga = new IntegerField();
        carga.setPlaceholder("Carga (h)");
        carga.setMin(0);
        Button add = new Button("Adicionar", VaadinIcon.PLUS.create(), e -> {
            try {
                service.criar(new MateriaRequest(nome.getValue(), CORES.get(cor.getValue()), carga.getValue()), email);
                nome.clear();
                carga.clear();
                atualizar();
            } catch (Exception ex) {
                Sessao.erro(ex);
            }
        });
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Div form = new Div(nome, cor, carga, add);
        form.addClassName("form-linha");
        add(new H2("Matérias"), form, lista);
        atualizar();
    }

    private void atualizar() {
        lista.removeAll();
        for (MateriaResponse m : service.listar(email)) {
            Span chip = new Span(m.nome());
            chip.addClassName("chip");
            chip.getStyle().set("--cor", m.cor());
            Button x = new Button(VaadinIcon.TRASH.create(), e -> { service.deletar(m.id(), email); atualizar(); });
            x.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            x.getElement().setAttribute("aria-label", "Excluir matéria (apaga também tarefas e sessões dela)");
            Div l = new Div(chip, new Span(m.cargaHoraria() + " h"), x);
            l.addClassName("tarefa");
            lista.add(l);
        }
    }
}
