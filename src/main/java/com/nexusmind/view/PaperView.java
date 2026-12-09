
package com.nexusmind.view;

import com.nexusmind.entity.Paper;
import com.nexusmind.service.PaperService;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Route(value = "papers", layout = MainLayout.class)
@PageTitle("Papers | NexusMind")

public class PaperView extends VerticalLayout {

    private final PaperService paperService;

    private final Grid<Paper> paperGrid = new Grid<>(Paper.class, false);

    private final TextField titleField = new TextField("Paper Title");
    private final TextField authorField = new TextField("Authors");
    private final TextField journalField = new TextField("Journal");
    private final IntegerField yearField = new IntegerField("Publication Year");

    private final TextField searchField = new TextField();

    public PaperView(PaperService paperService) {

        this.paperService = paperService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        // Page heading
        H2 heading = new H2("Literature Library");

        Paragraph description = new Paragraph(
            "Manage, search and organize your academic literature."
        );

        // Search section
        searchField.setPlaceholder("Search by title or author...");
        searchField.setClearButtonVisible(true);
        searchField.setWidth("350px");

        Button searchButton = new Button("Search", e -> searchPapers());

        Button resetButton = new Button("Show All", e -> {
            searchField.clear();
            refreshPapers();
        });

        HorizontalLayout searchLayout = new HorizontalLayout(
            searchField, searchButton, resetButton
        );

        searchLayout.setAlignItems(Alignment.END);

        // Add paper form
        titleField.setWidthFull();
        authorField.setWidthFull();
        journalField.setWidthFull();

        yearField.setMin(1000);
        yearField.setMax(2100);
        yearField.setWidthFull();

        Button addButton = new Button(
            "Add Paper", e -> addPaper()
        );

        VerticalLayout formLayout = new VerticalLayout(
            new H2("Add New Paper"),
            titleField,
            authorField,
            journalField,
            yearField,
            addButton
        );

        formLayout.setPadding(true);
        formLayout.setSpacing(true);

        formLayout.getStyle()
            .set("border", "1px solid var(--lumo-contrast-20pct)")
            .set("border-radius", "12px")
            .set("padding", "20px");

        // Paper table
        paperGrid.addColumn(Paper::getTitle)
            .setHeader("Title")
            .setAutoWidth(true)
            .setFlexGrow(2);

        paperGrid.addColumn(Paper::getAuthors)
            .setHeader("Authors")
            .setAutoWidth(true);

        paperGrid.addColumn(Paper::getJournal)
            .setHeader("Journal")
            .setAutoWidth(true);

        paperGrid.addColumn(paper ->
            paper.getPublicationYear() == null
                ? ""
                : paper.getPublicationYear().toString()
        ).setHeader("Year");

        paperGrid.setWidthFull();
        paperGrid.setHeight("400px");

        add(
            heading,
            description,
            searchLayout,
            formLayout,
            new H2("All Papers"),
            paperGrid
        );

        refreshPapers();
    }

    // Add a new paper
    private void addPaper() {

        String title = titleField.getValue();
        String authors = authorField.getValue();
        String journal = journalField.getValue();
        Integer year = yearField.getValue();

        if (title == null || title.trim().isEmpty()) {
            Notification.show("Paper title cannot be empty.");
            return;
        }

        try {

            paperService.addPaper(
                title.trim(),
                authors == null ? "" : authors.trim(),
                journal == null ? "" : journal.trim(),
                year
            );

            Notification.show("Paper added successfully!");

            titleField.clear();
            authorField.clear();
            journalField.clear();
            yearField.clear();

            refreshPapers();

        } catch (Exception ex) {

            Notification.show(
                "Failed to add paper: " + ex.getMessage(),
                5000,
                Notification.Position.MIDDLE
            );
        }
    }

    // Search papers
    private void searchPapers() {

        String keyword = searchField.getValue();

        if (keyword == null || keyword.trim().isEmpty()) {
            refreshPapers();
            return;
        }

        paperGrid.setItems(
            paperService.searchPapers(keyword.trim())
        );
    }

    // Refresh paper list
    private void refreshPapers() {

        paperGrid.setItems(
            paperService.getAllPapers()
        );
    }
}
