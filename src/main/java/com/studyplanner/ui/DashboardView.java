package com.studyplanner.ui;

import com.studyplanner.dto.EstatisticasResponse;
import com.studyplanner.service.EstatisticasService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;

import java.time.format.TextStyle;
import java.util.Locale;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Painel | Study Planner")
@PermitAll
public class DashboardView extends Div {

    public DashboardView(EstatisticasService service, AuthenticationContext ctx) {
        addClassName("pagina");
        EstatisticasResponse e = service.obter(Sessao.email(ctx), 7);

        add(new H2("Sua semana"));
        Div metricas = new Div(
                metrica("Foco hoje", Sessao.horas(e.focoHojeMin()), false),
                metrica("Sequência", e.sequenciaDias() + (e.sequenciaDias() == 1 ? " dia" : " dias"), false),
                metrica("Tarefas abertas", String.valueOf(e.tarefasAbertas()), false),
                metrica("Atrasadas", String.valueOf(e.tarefasAtrasadas()), e.tarefasAtrasadas() > 0));
        metricas.addClassName("metricas");
        add(metricas);

        int max = Math.max(1, e.porDia().stream().mapToInt(EstatisticasResponse.Dia::focoMin).max().orElse(1));
        Div barras = new Div();
        barras.addClassName("barras");
        for (EstatisticasResponse.Dia d : e.porDia()) {
            Div barra = new Div();
            barra.addClassName("barra");
            barra.getStyle().set("--h", Math.max(4, d.focoMin() * 100 / max) + "%");
            barra.getElement().setProperty("title", Sessao.horas(d.focoMin()));
            Span dia = new Span(d.data().getDayOfWeek().getDisplayName(TextStyle.SHORT, new Locale("pt", "BR")));
            barras.add(new Div(barra, dia));
        }
        Div cartaoDias = new Div(new H2("Foco por dia"), barras);
        cartaoDias.addClassName("cartao");

        Div cartaoMaterias = new Div(new H2("Por matéria"));
        cartaoMaterias.addClassName("cartao");
        int maxM = Math.max(1, e.porMateria().stream().mapToInt(EstatisticasResponse.PorMateria::focoMin).max().orElse(1));
        if (e.porMateria().isEmpty()) cartaoMaterias.add(new Span("Nenhum foco registrado no período."));
        for (EstatisticasResponse.PorMateria m : e.porMateria()) {
            Div trilho = new Div();
            trilho.addClassName("trilho");
            Div cheio = new Div();
            cheio.getStyle().set("width", (m.focoMin() * 100 / maxM) + "%").set("background", m.cor() == null ? "#64748b" : m.cor());
            trilho.add(cheio);
            Div linha = new Div(new Span(m.nome() == null ? "Sem matéria" : m.nome()), new Span(Sessao.horas(m.focoMin())));
            linha.addClassName("linha");
            cartaoMaterias.add(linha, trilho);
        }
        Div grade = new Div(cartaoDias, cartaoMaterias);
        grade.addClassName("grade2");
        add(grade);

        if (e.sessoesPlanejadasSemana() > 0) {
            add(new Span("Cronograma da semana: " + e.sessoesConcluidasSemana() + " de "
                    + e.sessoesPlanejadasSemana() + " sessões concluídas."));
        }
    }

    private Div metrica(String rotulo, String valor, boolean alerta) {
        Span v = new Span(valor);
        v.addClassName("valor");
        Div d = new Div(v, new Span(rotulo));
        d.addClassNames("metrica", alerta ? "alerta" : "");
        return d;
    }
}
