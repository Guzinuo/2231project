package com.nexusmind.notes;

import com.nexusmind.entity.Note;
import com.nexusmind.repository.NoteRepository;
import com.nexusmind.repository.PaperRepository;
import com.nexusmind.service.NoteService;
import com.nexusmind.service.NoteLinkService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class NotesRecycleBinService {
    private final DeletedNoteRepository deletedNotes;
    private final NoteRepository notes;
    private final PaperRepository papers;
    private final NoteService noteService;
    private final NoteLinkService links;

    public NotesRecycleBinService(DeletedNoteRepository deletedNotes, NoteRepository notes,
            PaperRepository papers, NoteService noteService, NoteLinkService links) {
        this.deletedNotes = deletedNotes;
        this.notes = notes;
        this.papers = papers;
        this.noteService = noteService;
        this.links = links;
    }

    /** Snapshot and delete live note/edges in the SAME transaction. */
    @Transactional
    public void moveToTrash(Long noteId) {
        Note current = notes.findById(noteId)
            .orElseThrow(() -> new IllegalArgumentException("Note no longer exists."));
        Long paperId = current.getPaper() == null ? null : current.getPaper().getId();
        deletedNotes.save(new DeletedNote(current.getTitle(), current.getContent(), paperId, Instant.now()));
        noteService.deleteNote(noteId);
    }

    @Transactional(readOnly = true)
    public List<DeletedNote> recoverableNotes() {
        return deletedNotes.findByExpiresAtAfterOrderByDeletedAtDesc(Instant.now());
    }

    /** The original title and body are restored as a new live Note ID. */
    @Transactional
    public Note restore(Long snapshotId) {
        DeletedNote snapshot = deletedNotes.findForRestore(snapshotId)
            .orElseThrow(() -> new IllegalArgumentException("This deleted note is no longer available."));
        if (RecycleBinPolicy.isExpired(snapshot.getExpiresAt(), Instant.now())) {
            throw new IllegalArgumentException("The 30-day recovery period has expired.");
        }
        if (notes.findAll().stream().anyMatch(n -> sameTitle(n.getTitle(), snapshot.getTitle()))) {
            throw new IllegalArgumentException("A note with the same title already exists. Rename it before restoring.");
        }
        Long paperId = snapshot.getPaperId();
        if (paperId != null && !papers.existsById(paperId)) paperId = null;
        Note restored = noteService.addNote(snapshot.getTitle(), snapshot.getContent(), paperId);
        List<Note> all = notes.findAll();
        // Rebuild only explicit, unambiguous wiki links involving the restored note.
        // Do not recreate stale graph edges or modify the Markdown in other notes.
        for (Note source : all) {
            for (String title : NotesMarkdownSupport.wikiLinkTitles(source.getContent())) {
                List<Note> targets = all.stream().filter(n -> !Objects.equals(n.getId(), source.getId()))
                    .filter(n -> sameTitle(n.getTitle(), title)).toList();
                if (targets.size() != 1) continue;
                Note target = targets.get(0);
                if (!Objects.equals(source.getId(), restored.getId())
                        && !Objects.equals(target.getId(), restored.getId())) continue;
                if (!links.linkExists(source.getId(), target.getId())) {
                    links.createLink(source.getId(), target.getId());
                }
            }
        }
        deletedNotes.delete(snapshot);
        return restored;
    }

    /** Run at startup and then every hour. Expired notes are never listed or restorable. */
    @Scheduled(initialDelay = 0, fixedDelay = 3_600_000)
    @Transactional
    public void purgeExpiredNotes() {
        deletedNotes.purgeExpired(Instant.now());
    }

    private static boolean sameTitle(String left, String right) {
        return left != null && right != null
            && left.trim().toLowerCase(Locale.ROOT).equals(right.trim().toLowerCase(Locale.ROOT));
    }
}
