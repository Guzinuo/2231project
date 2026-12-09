package com.nexusmind.view;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
@Route(value = "graph", layout = MainLayout.class)
@PageTitle("Knowledge Graph | NexusMind")
public class GraphView extends VerticalLayout {
    public GraphView() { add(new H2("Knowledge Graph"), new Paragraph("Knowledge graph visualization and statistics will be integrated by Member D.")); }
}
