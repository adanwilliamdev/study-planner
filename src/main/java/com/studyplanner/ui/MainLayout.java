package com.studyplanner.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.spring.security.AuthenticationContext;

public class MainLayout extends AppLayout {

    public MainLayout(AuthenticationContext ctx) {
        setPrimarySection(Section.DRAWER);
        Span marca = new Span("Study Planner");
        marca.addClassName("marca");

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Painel", DashboardView.class, VaadinIcon.DASHBOARD.create()),
                new SideNavItem("Tarefas", TarefasView.class, VaadinIcon.CHECK_SQUARE_O.create()),
                new SideNavItem("Foco", FocoView.class, VaadinIcon.TIMER.create()),
                new SideNavItem("Matérias", MateriasView.class, VaadinIcon.BOOK.create()));

        Button sair = new Button("Sair", VaadinIcon.SIGN_OUT.create(), e -> ctx.logout());
        sair.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        sair.addClassName("sair");
        addToDrawer(marca, nav, sair);
        addToNavbar(true, new com.vaadin.flow.component.applayout.DrawerToggle());
    }
}
