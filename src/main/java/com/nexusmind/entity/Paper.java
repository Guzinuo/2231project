package com.nexusmind.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "papers")
public class Paper {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 300)
    private String title;
    @Column(length = 200)
    private String authors;
    @Column(length = 150)
    private String journal;
    private Integer publicationYear;
    @Column(length = 1000)
    private String filePath;
    @Column(length = 2000)
    private String extractedText;
    private LocalDateTime createdAt;

    public Paper() {}
    public Paper(String title, String authors, String journal, Integer publicationYear) {
        this.title = title; this.authors = authors; this.journal = journal;
        this.publicationYear = publicationYear; this.createdAt = LocalDateTime.now();
    }
    @PrePersist void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthors() { return authors; }
    public void setAuthors(String authors) { this.authors = authors; }
    public String getJournal() { return journal; }
    public void setJournal(String journal) { this.journal = journal; }
    public Integer getPublicationYear() { return publicationYear; }
    public void setPublicationYear(Integer publicationYear) { this.publicationYear = publicationYear; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getExtractedText() { return extractedText; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
