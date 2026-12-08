package com.studyplanner.ui;

import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;

@CssImport("./styles/app.css")
@PWA(name = "Study Planner", shortName = "Estudos")
public class AppShell implements AppShellConfigurator {
}
