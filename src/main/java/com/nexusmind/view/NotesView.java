package com.nexusmind.view;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.NoteLink;
import com.nexusmind.entity.Paper;
import com.nexusmind.notes.NotesMarkdownSupport;
import com.nexusmind.notes.DeletedNote;
import com.nexusmind.notes.NotesRecycleBinService;
import com.nexusmind.notes.RecycleBinPolicy;
import com.nexusmind.repository.NoteRepository;
import com.nexusmind.service.NoteLinkService;
import com.nexusmind.service.NoteService;
import com.nexusmind.service.PaperService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Route(value = "notes", layout = MainLayout.class)
@PageTitle("Notes | NexusMind")
public class NotesView extends VerticalLayout {
    private final NoteService noteService;
    private final NoteLinkService noteLinkService;
    private final PaperService paperService;
    private final NoteRepository noteRepository;

    private final VerticalLayout noteList = new VerticalLayout();
    private final TextField titleField = new TextField("Title");
    private final TextArea contentField = new TextArea("Markdown content");
    private final TextField searchField = new TextField("Search notes");
    private final ComboBox<Paper> paperField = new ComboBox<>("Associated paper (optional)");
    private final VerticalLayout preview = new VerticalLayout();
    private final VerticalLayout wikiLinks = new VerticalLayout();
    private final VerticalLayout backlinks = new VerticalLayout();
    private final Paragraph missingCount = new Paragraph();
    private final VerticalLayout missingNotes = new VerticalLayout();
    private final Paragraph diagnostics = new Paragraph();
    private Note selectedNote;
    private final NotesRecycleBinService recycleBin;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(ZoneId.systemDefault());

    public NotesView(NoteService noteService, NoteLinkService noteLinkService,
                     PaperService paperService, NoteRepository noteRepository,
                     NotesRecycleBinService recycleBin) {
        this.noteService = noteService;
        this.noteLinkService = noteLinkService;
        this.paperService = paperService;
        this.noteRepository = noteRepository;
        this.recycleBin = recycleBin;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 heading = new H2("Research Notes");
        Paragraph description = new Paragraph(
            "Create and edit Markdown notes, connect them with [[wiki links]], and associate notes with papers.");
        searchField.setPlaceholder("Search by title...");
        searchField.setClearButtonVisible(true);
        searchField.setWidthFull();
        // Live title search: synchronize each input change with the server.
        searchField.setValueChangeMode(ValueChangeMode.EAGER);
        searchField.addValueChangeListener(e -> refreshNoteList());
        noteList.setPadding(false);
        noteList.setSpacing(false);
        noteList.setWidth("220px");
        noteList.setMinWidth("200px");
        noteList.getStyle().set("flex-shrink", "0");

        titleField.setWidthFull();
        contentField.setWidthFull();
        contentField.setMinHeight("230px");
        contentField.setPlaceholder("# A heading\n\nWrite Markdown. Link notes with [[Another note]].");
        paperField.setWidthFull();
        paperField.setItems(paperService.getAllPapers());
        paperField.setItemLabelGenerator(p -> paperLabel(p));

        Button newButton = new Button("New note", e -> clearEditor());
        Button saveButton = new Button("Save", e -> saveNote());
        Button deleteButton = new Button("Delete", e -> deleteSelectedNote());
        Button previewButton = new Button("Refresh preview", e -> refreshPreview());
        HorizontalLayout actions = new HorizontalLayout(newButton, saveButton, deleteButton, previewButton);
        actions.setWrap(true);

        VerticalLayout editor = new VerticalLayout(titleField, contentField, paperField, actions,
            new H3("Preview"), preview);
        editor.setPadding(false);
        editor.setWidth("auto");
        editor.setMinWidth("360px");
        preview.setPadding(true);
        preview.setSpacing(false);
        preview.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)")
            .set("border-radius", "8px").set("min-height", "80px");

        missingCount.getStyle().set("font-weight", "600");
        missingNotes.setPadding(false);
        missingNotes.setSpacing(false);
        VerticalLayout connections = new VerticalLayout(new H3("Wiki links"), wikiLinks,
            new H3("Backlinks"), backlinks, new H3("Link checks"),
            missingCount, new Paragraph("Workspace: unresolved references and recently deleted notes. Deleted notes are recoverable for 30 days."),
            new Button("Refresh link checks", e -> refreshMissingNotes()), missingNotes, diagnostics);
        connections.setPadding(false);
        connections.setWidth("260px");
        connections.setMinWidth("240px");
        connections.getStyle().set("flex-shrink", "0");
        HorizontalLayout workspace = new HorizontalLayout(noteList, editor, connections);
        workspace.setWidthFull();
        workspace.getStyle().set("overflow-x", "auto");
        workspace.setAlignItems(Alignment.START);
        workspace.setFlexGrow(1, editor);

        add(heading, description, searchField, workspace);
        clearEditor();
        refreshNoteList();
    }

    private void saveNote() {
        String title = titleField.getValue() == null ? "" : titleField.getValue().trim();
        if (title.isEmpty()) {
            Notification.show("Note title cannot be empty.");
            return;
        }
        String content = contentField.getValue() == null ? "" : contentField.getValue();
        try {
            if (selectedNote == null) {
                Paper paper = paperField.getValue();
                selectedNote = noteService.addNote(title, content, paper == null ? null : paper.getId());
            } else {
                Long selectedPaperId = paperField.getValue() == null ? null : paperField.getValue().getId();
                Long currentPaperId = selectedNote.getPaper() == null ? null : selectedNote.getPaper().getId();
                if (!Objects.equals(selectedPaperId, currentPaperId)) {
                    Note editable = noteRepository.findById(selectedNote.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Note no longer exists."));
                    editable.setPaper(paperField.getValue());
                    noteRepository.save(editable);
                }
                selectedNote = noteService.updateNote(selectedNote.getId(), title, content);
            }
            createResolvedLinks(selectedNote, content);
            refreshNoteList();
            refreshConnections();
            refreshPreview();
            Notification.show("Note saved.");
        } catch (RuntimeException ex) {
            Notification.show("Could not save note: " + safeMessage(ex), 5000, Notification.Position.MIDDLE);
        }
    }

    private void createResolvedLinks(Note source, String markdown) {
        List<Note> allNotes = noteService.getAllNotes();
        for (String title : NotesMarkdownSupport.wikiLinkTitles(markdown)) {
            List<Note> matches = allNotes.stream()
                .filter(n -> n.getId() != null && !n.getId().equals(source.getId()))
                .filter(n -> sameTitle(n.getTitle(), title)).toList();
            if (matches.isEmpty()) continue;
            Note target = matches.get(0);
            if (!noteLinkService.linkExists(source.getId(), target.getId())) {
                noteLinkService.createLink(source.getId(), target.getId());
            }
        }
    }

    private void deleteSelectedNote() {
        if (selectedNote == null) {
            Notification.show("Select a saved note before deleting.");
            return;
        }
        try {
            Long deletedId = selectedNote.getId();
            String deletedTitle = selectedNote.getTitle();
            recycleBin.moveToTrash(deletedId);
            // NoteService removes database edges. Keep source Markdown unchanged,
            // so existing [[title]] references become unresolved automatically.
            List<Note> remaining = noteService.getAllNotes();
            List<String> existingTitles = remaining.stream().map(Note::getTitle).toList();
            List<Note> affected = remaining.stream()
                .filter(n -> NotesMarkdownSupport.missingWikiLinkTitles(n.getContent(), existingTitles)
                    .stream().anyMatch(title -> sameTitle(title, deletedTitle)))
                .sorted(Comparator.comparing(Note::getTitle, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Note::getId))
                .toList();
            clearEditor();
            if (!affected.isEmpty()) {
                searchField.clear();
                refreshNoteList();
                loadNote(affected.get(0));
                Notification.show("Moved to Recently deleted: " + deletedTitle + ". Affected notes: " + affected.size());
            } else {
                refreshNoteList();
                Notification.show("Moved to Recently deleted: " + deletedTitle);
            }
        } catch (RuntimeException ex) {
            Notification.show("Could not delete note: " + safeMessage(ex), 5000, Notification.Position.MIDDLE);
        }
    }

    private void refreshNoteList() {
        noteList.removeAll();
        String keyword = searchField.getValue();
        List<Note> notes = new ArrayList<>(noteService.searchNotes(keyword));
        boolean filtering = keyword != null && !keyword.isBlank();
        String count = notes.size() + (filtering ? " matching" : "")
            + (notes.size() == 1 ? " note" : " notes");
        searchField.setHelperText(count);
        notes.sort(Comparator.comparing(Note::getTitle, String.CASE_INSENSITIVE_ORDER));
        for (Note note : notes) {
            Button open = new Button(note.getTitle(), e -> loadNote(note));
            open.setWidthFull();
            noteList.add(open);
        }
        if (notes.isEmpty()) noteList.add(new Paragraph("No notes found."));
    }

    private void loadNote(Note note) {
        selectedNote = noteService.getNoteById(note.getId()).orElse(null);
        if (selectedNote == null) {
            Notification.show("This note was removed. Refresh the list and try again.");
            refreshNoteList();
            return;
        }
        titleField.setValue(selectedNote.getTitle() == null ? "" : selectedNote.getTitle());
        contentField.setValue(selectedNote.getContent() == null ? "" : selectedNote.getContent());
        Long paperId = selectedNote.getPaper() == null ? null : selectedNote.getPaper().getId();
        paperField.setValue(paperId == null ? null : paperService.getAllPapers().stream()
            .filter(p -> paperId.equals(p.getId())).findFirst().orElse(null));
        refreshConnections();
        refreshPreview();
    }

    private void clearEditor() {
        selectedNote = null;
        titleField.clear();
        contentField.clear();
        paperField.clear();
        wikiLinks.removeAll();
        backlinks.removeAll();
        refreshMissingNotes();
        diagnostics.setText("Save a note to check its links.");
        refreshPreview();
    }

    private void refreshPreview() {
        preview.removeAll();
        Div rendered = new Div();
        rendered.getElement().setProperty("innerHTML", NotesMarkdownSupport.render(contentField.getValue()));
        preview.add(rendered);
    }

    private void refreshConnections() {
        if (selectedNote == null || selectedNote.getId() == null) return;
        List<Note> allNotes = noteService.getAllNotes();
        List<NoteLink> allLinks = noteLinkService.getAllLinks();
        List<String> titles = NotesMarkdownSupport.wikiLinkTitles(contentField.getValue());
        wikiLinks.removeAll();
        backlinks.removeAll();
        List<String> warnings = new ArrayList<>();
        Set<String> seenTitles = new HashSet<>();
        List<String> missing = NotesMarkdownSupport.missingWikiLinkTitles(
            contentField.getValue(), allNotes.stream().map(Note::getTitle).toList());
        refreshMissingNotes(allNotes);

        for (String title : titles) {
            if (!seenTitles.add(title.toLowerCase(Locale.ROOT))) {
                warnings.add("Repeated wiki link: " + title);
                continue;
            }
            List<Note> matches = allNotes.stream()
                .filter(n -> n.getId() != null && !n.getId().equals(selectedNote.getId()))
                .filter(n -> sameTitle(n.getTitle(), title)).toList();
            if (matches.isEmpty()) {
                if (sameTitle(title, selectedNote.getTitle())) {
                    warnings.add("Self link ignored: " + title);
                } else {
                    Paragraph unavailable = new Paragraph(title + " (unavailable)");
                    unavailable.getStyle().set("color", "var(--lumo-secondary-text-color)");
                    wikiLinks.add(unavailable);
                }
            } else {
                if (matches.size() > 1) warnings.add("Duplicate title: " + title + " (ambiguous target)");
                Note target = matches.get(0);
                Button open = new Button(title + (matches.size() > 1 ? " (first match)" : ""), e -> loadNote(target));
                wikiLinks.add(open);
            }
        }
        if (titles.isEmpty()) wikiLinks.add(new Paragraph("No wiki links in this note."));

        List<Note> incoming = allLinks.stream()
            .filter(link -> link.getTargetNote() != null && selectedNote.getId().equals(link.getTargetNote().getId()))
            .map(link -> link.getSourceNote() == null ? null : link.getSourceNote().getId())
            .filter(Objects::nonNull)
            .map(sourceId -> allNotes.stream().filter(n -> sourceId.equals(n.getId())).findFirst().orElse(null))
            .filter(Objects::nonNull)
            .distinct().toList();
        for (Note source : incoming) {
            boolean stillReferenced = NotesMarkdownSupport.wikiLinkTitles(source.getContent()).stream()
                .anyMatch(t -> sameTitle(t, selectedNote.getTitle()));
            Button open = new Button(source.getTitle() + (stillReferenced ? "" : " (stale link)"), e -> loadNote(source));
            backlinks.add(open);
            if (!stillReferenced) warnings.add("Stale stored link from: " + source.getTitle());
        }
        if (incoming.isEmpty()) backlinks.add(new Paragraph("No backlinks yet."));

        for (Note note : allNotes) {
            if (note.getId() != null && !note.getId().equals(selectedNote.getId())
                    && sameTitle(note.getTitle(), selectedNote.getTitle())) {
                warnings.add("Another note has the same title: " + note.getTitle());
                break;
            }
        }
        diagnostics.setText(warnings.isEmpty()
            ? (missing.isEmpty() ? "No missing, duplicate or stale links in this note." : "")
            : String.join("; ", warnings));
    }

    private void refreshMissingNotes() {
        refreshMissingNotes(noteService.getAllNotes());
    }

    private void refreshMissingNotes(List<Note> allNotes) {
        List<String> existingTitles = allNotes.stream().map(Note::getTitle).toList();
        List<DeletedNote> snapshots = recycleBin.recoverableNotes();
        List<String> markdowns = allNotes.stream().map(Note::getContent).toList();
        List<String> missing = NotesMarkdownSupport.workspaceMissingNoteTitles(
            markdowns, existingTitles, snapshots.stream().map(DeletedNote::getTitle).toList());
        missingCount.setText("Missing notes: " + missing.size());
        missingCount.getStyle().set("color", missing.isEmpty()
            ? "var(--lumo-secondary-text-color)" : "var(--lumo-error-text-color)");
        missingCount.getStyle().set("white-space", "nowrap");
        missingNotes.removeAll();
        for (String missingTitle : missing) {
            // Recoverable entries are displayed below with the Restore button.
            if (snapshots.stream().anyMatch(d -> sameTitle(d.getTitle(), missingTitle))) continue;
            Paragraph label = new Paragraph(missingTitle);
            label.getStyle().set("margin", "0").set("overflow-wrap", "anywhere");
            missingNotes.add(label, new Paragraph("Unresolved reference — no recoverable copy."));
        }
        if (missing.isEmpty()) missingNotes.add(new Paragraph("No missing notes."));
        missingNotes.add(new H3("Recently deleted (" + snapshots.size() + ")"));
        if (snapshots.isEmpty()) missingNotes.add(new Paragraph("Recycle bin is empty."));
        Instant now = Instant.now();
        for (DeletedNote snapshot : snapshots) {
            Paragraph title = new Paragraph(snapshot.getTitle());
            title.getStyle().set("font-weight", "600").set("margin", "0")
                .set("overflow-wrap", "anywhere");
            long days = RecycleBinPolicy.daysRemaining(snapshot.getExpiresAt(), now);
            Paragraph time = new Paragraph(days + " day(s) remaining · Expires " + DATE.format(snapshot.getExpiresAt()));
            time.getStyle().set("font-size", "var(--lumo-font-size-xs)").set("margin", "0");
            boolean conflict = existingTitles.stream().anyMatch(t -> sameTitle(t, snapshot.getTitle()));
            Button restore = new Button("Restore", e -> restoreDeletedNote(snapshot.getId()));
            restore.setEnabled(days > 0 && !conflict);
            VerticalLayout row = new VerticalLayout(title, time, restore);
            row.setPadding(true);
            row.setSpacing(false);
            row.getStyle().set("border", "1px solid var(--lumo-contrast-20pct)").set("border-radius", "8px");
            if (conflict) row.add(new Paragraph("Title already exists. Rename the active note before restoring."));
            missingNotes.add(row);
        }
    }

    private void restoreDeletedNote(Long snapshotId) {
        try {
            Note restored = recycleBin.restore(snapshotId);
            searchField.clear();
            refreshNoteList();
            loadNote(restored);
            Notification.show("Note restored: " + restored.getTitle());
        } catch (RuntimeException ex) {
            Notification.show("Could not restore note: " + safeMessage(ex), 5000, Notification.Position.MIDDLE);
            refreshMissingNotes();
        }
    }

    private static boolean sameTitle(String left, String right) {
        return left != null && right != null
            && left.trim().toLowerCase(Locale.ROOT).equals(right.trim().toLowerCase(Locale.ROOT));
    }

    private static String paperLabel(Paper paper) {
        String year = paper.getPublicationYear() == null ? "" : " (" + paper.getPublicationYear() + ")";
        return paper.getTitle() + year;
    }

    private static String safeMessage(RuntimeException ex) {
        return ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
    }
}
