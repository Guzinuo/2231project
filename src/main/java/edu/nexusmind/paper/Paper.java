package edu.nexusmind.paper;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;

@Entity
public class Paper {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, unique = true, length = 40)
    private String storageKey;

    @Lob
    @Column(nullable = false)
    private String extractedText;

    @Column(nullable = false)
    private Instant uploadedAt;

    protected Paper() {
    }

    public Paper(String title, String storageKey, String extractedText, Instant uploadedAt) {
        this.title = title;
        this.storageKey = storageKey;
        this.extractedText = extractedText;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getStorageKey() { return storageKey; }
    public String getExtractedText() { return extractedText; }
    public Instant getUploadedAt() { return uploadedAt; }
}
