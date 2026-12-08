package com.studyplanner.ui;

import com.studyplanner.dto.FocoRequest;
import com.studyplanner.dto.MateriaResponse;
import com.studyplanner.service.FocoService;
import com.studyplanner.service.MateriaService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

import java.util.List;

/** Pomodoro: o anel enche conforme o tempo passa; ao fechar o bloco, o foco e registrado. */
@Route(value = "foco", layout = MainLayout.class)
@PageTitle("Foco | Study Planner")
@PermitAll
public class FocoView extends Div {

    private final FocoService service;
    private final String email;
    private final Div anel = new Div();
    private final Span relogio = new Span();
    private final Select<Integer> duracao = new Select<>();
    private final ComboBox<MateriaResponse> materia = new ComboBox<>();
    private final Button iniciar = new Button("Iniciar");
    private int total;
    private int restante;
    private boolean rodando;
    private Registration poll;

    public FocoView(FocoService service, MateriaService materias, AuthenticationContext ctx) {
        this.service = service;
        this.email = Sessao.email(ctx);
        addClassName("pagina");

        duracao.setItems(List.of(15, 25, 50));
        duracao.setValue(25);
        duracao.setItemLabelGenerator(m -> m + " min");
        duracao.addValueChangeListener(e -> { if (!rodando) zerar(); });
        materia.setPlaceholder("Matéria (opcional)");
        materia.setItems(materias.listar(email));
        materia.setItemLabelGenerator(MateriaResponse::nome);
        materia.setClearButtonVisible(true);

        anel.addClassName("anel");
        relogio.addClassName("relogio");
        anel.add(relogio);
        iniciar.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        iniciar.addClickListener(e -> { rodando = !rodando; iniciar.setText(rodando ? "Pausar" : "Continuar"); });
        Button reiniciar = new Button("Zerar", e -> zerar());
        reiniciar.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Div controles = new Div(duracao, materia);
        controles.addClassName("form-linha");
        Div botoes = new Div(iniciar, reiniciar);
        botoes.addClassName("form-linha");
        Div palco = new Div(anel, controles, botoes);
        palco.addClassName("palco");
        add(new H2("Foco"), palco);
        zerar();
    }

    private void zerar() {
        rodando = false;
        total = duracao.getValue() * 60;
        restante = total;
        iniciar.setText("Iniciar");
        desenhar();
    }

    private void desenhar() {
        relogio.setText(String.format("%02d:%02d", restante / 60, restante % 60));
        anel.getStyle().set("--p", (360 * (total - restante) / Math.max(1, total)) + "deg");
    }

    private void tick() {
        if (!rodando) return;
        restante--;
        desenhar();
        if (restante <= 0) {
            try {
                service.registrar(new FocoRequest(total / 60, materia.getValue() == null ? null : materia.getValue().id()), email);
                Notification.show("Bloco concluído: " + total / 60 + " min de foco registrados.", 5000, Notification.Position.MIDDLE);
            } catch (Exception ex) {
                Sessao.erro(ex);
            }
            zerar();
        }
    }

    @Override
    protected void onAttach(AttachEvent e) {
        UI ui = e.getUI();
        ui.setPollInterval(1000);
        poll = ui.addPollListener(p -> tick());
    }

    @Override
    protected void onDetach(DetachEvent e) {
        e.getUI().setPollInterval(-1);
        if (poll != null) poll.remove();
    }
}
