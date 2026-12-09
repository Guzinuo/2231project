package com.nexusmind.view;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.theme.lumo.LumoUtility;

public class MainLayout extends AppLayout {
    public MainLayout() {
        H1 logo = new H1("NexusMind");
        logo.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);
        VerticalLayout menu = new VerticalLayout(
                logo,
                new RouterLink("Dashboard", DashboardView.class),
                new RouterLink("Papers / PDF", PaperView.class),
                new RouterLink("Notes", NotesView.class),
                new RouterLink("Knowledge Graph", GraphView.class)
        );
        menu.setPadding(true); menu.setSpacing(true); menu.setWidth("230px");
        addToDrawer(menu);
        addToNavbar(new Span("Academic Literature & Knowledge Management"));
    }
}
