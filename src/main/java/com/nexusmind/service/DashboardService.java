package com.nexusmind.service;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.Paper;
import com.nexusmind.repository.NoteRepository;
import com.nexusmind.repository.PaperRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DashboardService {
    private final PaperRepository paperRepository;
    private final NoteRepository noteRepository;
    public DashboardService(PaperRepository paperRepository, NoteRepository noteRepository) {
        this.paperRepository = paperRepository; this.noteRepository = noteRepository;
    }
    public long getPaperCount() { return paperRepository.count(); }
    public long getNoteCount() { return noteRepository.count(); }
    public List<Paper> getRecentPapers() { return paperRepository.findTop5ByOrderByCreatedAtDesc(); }
    public List<Note> getRecentNotes() { return noteRepository.findTop5ByOrderByUpdatedAtDesc(); }
}
