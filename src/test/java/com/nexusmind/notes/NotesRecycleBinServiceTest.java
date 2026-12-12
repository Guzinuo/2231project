package com.nexusmind.notes;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.Paper;
import com.nexusmind.repository.NoteRepository;
import com.nexusmind.repository.NoteLinkRepository;
import com.nexusmind.repository.PaperRepository;
import com.nexusmind.service.NoteService;
import com.nexusmind.service.NoteLinkService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import java.time.Duration;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.datasource.url=jdbc:h2:mem:member_c_recycle_test"})
@Import({NoteService.class, NoteLinkService.class, NotesRecycleBinService.class})
class NotesRecycleBinServiceTest {
    @Autowired NotesRecycleBinService bin;
    @Autowired NoteService notes;
    @Autowired NoteRepository repository;
    @Autowired NoteLinkRepository edges;
    @Autowired PaperRepository papers;
    @Autowired NoteLinkService links;
    @Autowired DeletedNoteRepository deleted;

    @BeforeEach void clearTestDatabase() {
        edges.deleteAll(); edges.flush();
        repository.deleteAll(); repository.flush();
        papers.deleteAll(); papers.flush();
        deleted.deleteAll(); deleted.flush();
    }

    @Test void deleteAndRestoreTitleContentPaperAndBothDirections() {
        Paper paper = papers.save(new Paper("Test paper", "Author", "Venue", 2024));
        Note source = notes.addNote("Source", "[[Target]]", null);
        Note other = notes.addNote("Other", "Other body", null);
        Note target = notes.addNote("Target", "# Original\n[[Other]]", paper.getId());
        links.createLink(source.getId(), target.getId());
        links.createLink(target.getId(), other.getId());
        bin.moveToTrash(target.getId());
        repository.flush();
        assertFalse(repository.existsById(target.getId()));
        assertTrue(edges.findByTargetNote_Id(target.getId()).isEmpty());
        assertTrue(edges.findBySourceNote_Id(target.getId()).isEmpty());
        DeletedNote saved = bin.recoverableNotes().get(0);
        assertEquals("Target", saved.getTitle());
        assertEquals("# Original\n[[Other]]", saved.getContent());
        assertEquals(paper.getId(), saved.getPaperId());
        assertEquals("[[Target]]", repository.findById(source.getId()).orElseThrow().getContent());
        Note restored = bin.restore(saved.getId());
        repository.flush();
        assertNotEquals(target.getId(), restored.getId());
        assertEquals("Target", restored.getTitle());
        assertEquals(saved.getContent(), restored.getContent());
        assertEquals(paper.getId(), restored.getPaper().getId());
        assertTrue(links.linkExists(source.getId(), restored.getId()));
        assertTrue(links.linkExists(restored.getId(), other.getId()));
        assertTrue(bin.recoverableNotes().isEmpty());
    }

    @Test void expiredSnapshotCannotBeRestoredAndIsPurged() {
        DeletedNote expired = deleted.saveAndFlush(new DeletedNote("Expired", "secret", null,
            Instant.now().minus(Duration.ofDays(31))));
        assertTrue(bin.recoverableNotes().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> bin.restore(expired.getId()));
        // Test purge in a separate test: the restore exception marks this transaction rollback-only.
    }

    @Test void purgeKeepsUnexpiredSnapshot() {
        DeletedNote expired = deleted.saveAndFlush(new DeletedNote("Expired", "x", null,
            Instant.now().minus(Duration.ofDays(31))));
        DeletedNote fresh = deleted.saveAndFlush(new DeletedNote("Fresh", "y", null, Instant.now()));
        bin.purgeExpiredNotes();
        deleted.flush();
        // JPQL bulk delete bypasses persistence context; verify using count and query.
        assertEquals(1, deleted.count());
        assertEquals(fresh.getId(), bin.recoverableNotes().get(0).getId());
    }

    @Test void duplicateTitleDoesNotOverwriteActiveNote() {
        notes.addNote("Same title", "active", null);
        DeletedNote snapshot = deleted.saveAndFlush(new DeletedNote("same TITLE", "old", null, Instant.now()));
        assertThrows(IllegalArgumentException.class, () -> bin.restore(snapshot.getId()));
        assertEquals(1, repository.count());
        assertEquals(1, deleted.count());
    }
}
