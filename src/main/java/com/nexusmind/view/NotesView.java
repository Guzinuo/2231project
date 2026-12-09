package com.nexusmind.view;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
@Route(value = "notes", layout = MainLayout.class)
@PageTitle("Notes | NexusMind")
public class NotesView extends VerticalLayout {
    public NotesView() { add(new H2("Notes"), new Paragraph("Markdown note editing and bidirectional links will be integrated by Member C.")); }
}
