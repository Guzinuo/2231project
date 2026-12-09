package com.nexusmind.view;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.Paper;
import com.nexusmind.service.DashboardService;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | NexusMind")
public class DashboardView extends VerticalLayout {
    public DashboardView(DashboardService service) {
        setPadding(true); setSpacing(true);
        add(new H2("Welcome to NexusMind"), new Paragraph("Your academic reading and knowledge workspace."));
        HorizontalLayout stats = new HorizontalLayout(statCard("Papers", service.getPaperCount()), statCard("Notes", service.getNoteCount()));
        stats.setWidthFull(); add(stats);
        Grid<Paper> papers = new Grid<>(Paper.class, false);
        papers.addColumn(Paper::getTitle).setHeader("Recent papers").setAutoWidth(true);
        papers.addColumn(Paper::getAuthors).setHeader("Authors");
        papers.addColumn(Paper::getPublicationYear).setHeader("Year");
        papers.setItems(service.getRecentPapers()); papers.setWidthFull();
        Grid<Note> notes = new Grid<>(Note.class, false);
        notes.addColumn(Note::getTitle).setHeader("Recent notes").setAutoWidth(true);
        notes.addColumn(n -> n.getPaper() == null ? "—" : n.getPaper().getTitle()).setHeader("Related paper");
        notes.addColumn(Note::getUpdatedAt).setHeader("Last updated");
        notes.setItems(service.getRecentNotes()); notes.setWidthFull();
        add(new H3("Recently added literature"), papers, new H3("Recently updated notes"), notes);
    }
    private VerticalLayout statCard(String label, long value) {
        VerticalLayout card = new VerticalLayout(new Paragraph(label), new H2(String.valueOf(value)));
        card.setPadding(true); card.setSpacing(false); card.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)").set("border-radius", "12px");
        return card;
    }
}
