package com.studyplanner.ui;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.security.core.userdetails.UserDetails;

/** Utilitarios compartilhados pelas telas. */
final class Sessao {
    private Sessao() {}

    static String email(AuthenticationContext ctx) {
        return ctx.getAuthenticatedUser(UserDetails.class).map(UserDetails::getUsername).orElseThrow();
    }

    static void erro(Exception e) {
        Notification n = Notification.show(e.getMessage() == null ? "Algo deu errado" : e.getMessage(), 4000,
                Notification.Position.BOTTOM_END);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    static String horas(long min) {
        return min < 60 ? min + " min" : (min / 60) + " h " + (min % 60 == 0 ? "" : (min % 60) + " min");
    }
}
