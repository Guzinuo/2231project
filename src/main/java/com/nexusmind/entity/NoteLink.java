package com.nexusmind.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "note_links", uniqueConstraints = @UniqueConstraint(columnNames = {"source_note_id", "target_note_id"}))
public class NoteLink {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_note_id", nullable = false)
    private Note sourceNote;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "target_note_id", nullable = false)
    private Note targetNote;
    private LocalDateTime createdAt;

    public NoteLink() {}
    public NoteLink(Note sourceNote, Note targetNote) { this.sourceNote = sourceNote; this.targetNote = targetNote; this.createdAt = LocalDateTime.now(); }
    @PrePersist void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public Note getSourceNote() { return sourceNote; }
    public void setSourceNote(Note sourceNote) { this.sourceNote = sourceNote; }
    public Note getTargetNote() { return targetNote; }
    public void setTargetNote(Note targetNote) { this.targetNote = targetNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
