package com.nexusmind.notes;

import jakarta.persistence.*;
import java.time.Instant;

/** Independent Member C snapshot; no foreign key to a deleted live note. */
@Entity
@Table(name = "member_c_deleted_notes", indexes = @Index(name = "idx_member_c_expiry", columnList = "expires_at"))
public class DeletedNote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 200)
    private String title;
    @Lob private String content;
    private Long paperId;
    @Column(name = "deleted_at", nullable = false)
    private Instant deletedAt;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected DeletedNote() {}
    public DeletedNote(String title, String content, Long paperId, Instant deletedAt) {
        this.title = title;
        this.content = content;
        this.paperId = paperId;
        this.deletedAt = deletedAt;
        this.expiresAt = RecycleBinPolicy.expiresAt(deletedAt);
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public Long getPaperId() { return paperId; }
    public Instant getDeletedAt() { return deletedAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
