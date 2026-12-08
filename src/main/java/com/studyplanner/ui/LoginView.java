package com.studyplanner.ui;

import com.studyplanner.dto.RegisterRequest;
import com.studyplanner.service.AuthService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("login")
@PageTitle("Entrar | Study Planner")
@AnonymousAllowed
public class LoginView extends Div implements BeforeEnterObserver {

    private final LoginForm form = new LoginForm();

    public LoginView(AuthService auth) {
        addClassName("login");
        Div marca = new Div(new H1("Hoje eu estudo."),
                new Paragraph("Matérias, prazos e blocos de foco no mesmo lugar, sem planilha."));
        marca.addClassName("login-marca");

        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("Entrar");
        i18n.getForm().setUsername("E-mail");
        i18n.getForm().setPassword("Senha");
        i18n.getForm().setSubmit("Entrar");
        i18n.getForm().setForgotPassword("Criar conta");
        i18n.getErrorMessage().setTitle("Não deu certo");
        i18n.getErrorMessage().setMessage("Confira e-mail e senha e tente de novo.");
        form.setI18n(i18n);
        form.setAction("login");
        form.addForgotPasswordListener(e -> abrirCadastro(auth));

        Div painel = new Div(form);
        painel.addClassName("login-painel");
        add(marca, painel);
    }

    private void abrirCadastro(AuthService auth) {
        Dialog d = new Dialog();
        d.setHeaderTitle("Criar conta");
        TextField nome = new TextField("Nome");
        EmailField email = new EmailField("E-mail");
        PasswordField senha = new PasswordField("Senha (mín. 6 caracteres)");
        VerticalLayout corpo = new VerticalLayout(nome, email, senha);
        corpo.setPadding(false);
        Button salvar = new Button("Cadastrar", e -> {
            try {
                if (nome.isEmpty() || email.isEmpty() || email.isInvalid() || senha.getValue().length() < 6) {
                    throw new IllegalArgumentException("Preencha nome, e-mail válido e senha com 6+ caracteres");
                }
                auth.registrar(new RegisterRequest(nome.getValue(), email.getValue(), senha.getValue()));
                Notification.show("Conta criada. Agora é só entrar.");
                d.close();
            } catch (Exception ex) {
                Sessao.erro(ex);
            }
        });
        salvar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        d.add(corpo);
        d.getFooter().add(new Button("Cancelar", e -> d.close()), salvar);
        d.open();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        form.setError(event.getLocation().getQueryParameters().getParameters().containsKey("error"));
    }
}
