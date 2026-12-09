
package com.nexusmind.service;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.NoteLink;
import com.nexusmind.repository.NoteLinkRepository;
import com.nexusmind.repository.NoteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class NoteLinkService {

    private final NoteLinkRepository noteLinkRepository;
    private final NoteRepository noteRepository;

    public NoteLinkService(
            NoteLinkRepository noteLinkRepository,
            NoteRepository noteRepository) {

        this.noteLinkRepository = noteLinkRepository;
        this.noteRepository = noteRepository;
    }

    // Create a link between two notes
    public NoteLink createLink(Long sourceNoteId, Long targetNoteId) {

        if (sourceNoteId.equals(targetNoteId)) {
            throw new IllegalArgumentException(
                "A note cannot be linked to itself."
            );
        }

        Note sourceNote = noteRepository.findById(sourceNoteId)
            .orElseThrow(() -> new IllegalArgumentException(
                "Source note not found: " + sourceNoteId
            ));

        Note targetNote = noteRepository.findById(targetNoteId)
            .orElseThrow(() -> new IllegalArgumentException(
                "Target note not found: " + targetNoteId
            ));

        if (noteLinkRepository.existsBySourceNote_IdAndTargetNote_Id(
        	    sourceNoteId, targetNoteId
        		)) {

            throw new IllegalArgumentException(
                "This link already exists."
            );
        }

        NoteLink link = new NoteLink(sourceNote, targetNote);

        return noteLinkRepository.save(link);
    }

    // Get links originating from a note
    @Transactional(readOnly = true)
    public List<NoteLink> getOutgoingLinks(Long noteId) {
        return noteLinkRepository.findBySourceNote_Id(noteId);
    }

    // Get links pointing to a note
    @Transactional(readOnly = true)
    public List<NoteLink> getIncomingLinks(Long noteId) {
        return noteLinkRepository.findBySourceNote_Id(noteId);
    }

    // Get all links
    @Transactional(readOnly = true)
    public List<NoteLink> getAllLinks() {
        return noteLinkRepository.findAll();
    }

    // Delete a link by ID
    public void deleteLink(Long linkId) {

        if (!noteLinkRepository.existsById(linkId)) {
            throw new IllegalArgumentException(
                "Link not found: " + linkId
            );
        }

        noteLinkRepository.deleteById(linkId);
    }

    // Check whether a link exists
    @Transactional(readOnly = true)
    public boolean linkExists(Long sourceNoteId, Long targetNoteId) {
        return noteLinkRepository
            .existsBySourceNote_IdAndTargetNote_Id(
            	    sourceNoteId, targetNoteId
            		);
    }
}

