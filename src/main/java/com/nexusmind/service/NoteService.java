
package com.nexusmind.service;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.NoteLink;
import com.nexusmind.entity.Paper;

import com.nexusmind.repository.NoteRepository;
import com.nexusmind.repository.PaperRepository;
import com.nexusmind.repository.NoteLinkRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class NoteService {

    private final NoteRepository noteRepository;
    private final PaperRepository paperRepository;
    private final NoteLinkRepository noteLinkRepository;

    public NoteService(
            NoteRepository noteRepository,
            PaperRepository paperRepository,
            NoteLinkRepository noteLinkRepository) {

        this.noteRepository = noteRepository;
        this.paperRepository = paperRepository;
        this.noteLinkRepository = noteLinkRepository;
    }

    // Create a new note
    public Note addNote(
            String title,
            String content,
            Long paperId) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                "Note title cannot be empty."
            );
        }

        Paper paper = null;

        if (paperId != null) {
            paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new IllegalArgumentException(
                    "Paper not found: " + paperId
                ));
        }

        Note note = new Note(title, content, paper);

        return noteRepository.save(note);
    }

    // Get all notes
    @Transactional(readOnly = true)
    public List<Note> getAllNotes() {
        return noteRepository.findAll();
    }

    // Get a note by ID
    @Transactional(readOnly = true)
    public Optional<Note> getNoteById(Long id) {
        return noteRepository.findById(id);
    }

    // Get recent notes
    @Transactional(readOnly = true)
    public List<Note> getRecentNotes() {
        return noteRepository.findTop5ByOrderByUpdatedAtDesc();
    }

    // Search notes by title
    @Transactional(readOnly = true)
    public List<Note> searchNotes(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return noteRepository.findAll();
        }

        return noteRepository.findByTitleContainingIgnoreCase(
            keyword.trim()
        );
    }

    // Update an existing note
    public Note updateNote(
            Long id,
            String title,
            String content) {

        Note note = noteRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "Note not found: " + id
            ));

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                "Note title cannot be empty."
            );
        }

        note.setTitle(title);
        note.setContent(content);

        return noteRepository.save(note);
    }

    // Delete a note and its associated links
    public void deleteNote(Long id) {

        Note note = noteRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "Note not found: " + id
            ));

        List<NoteLink> outgoing =
            noteLinkRepository.findBySourceNote_Id(id);

        List<NoteLink> incoming =
            noteLinkRepository.findByTargetNote_Id(id);

        noteLinkRepository.deleteAll(outgoing);
        noteLinkRepository.deleteAll(incoming);

        noteRepository.delete(note);
    }
}
