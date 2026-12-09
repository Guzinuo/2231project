
package com.nexusmind.service;

import com.nexusmind.entity.Paper;
import com.nexusmind.repository.PaperRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PaperService {

    private final PaperRepository paperRepository;

    public PaperService(PaperRepository paperRepository) {
        this.paperRepository = paperRepository;
    }

    // Add a new paper
    public Paper addPaper(
            String title,
            String authors,
            String journal,
            Integer publicationYear) {

        Paper paper = new Paper(
            title,
            authors,
            journal,
            publicationYear
        );

        return paperRepository.save(paper);
    }

    // Get all papers
    @Transactional(readOnly = true)
    public List<Paper> getAllPapers() {
        return paperRepository.findAll();
    }

    // Get a paper by ID
    @Transactional(readOnly = true)
    public Optional<Paper> getPaperById(Long id) {
        return paperRepository.findById(id);
    }

    // Get the five most recently added papers
    @Transactional(readOnly = true)
    public List<Paper> getRecentPapers() {
        return paperRepository.findTop5ByOrderByCreatedAtDesc();
    }

    // Search papers by title or authors
    @Transactional(readOnly = true)
    public List<Paper> searchPapers(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return paperRepository.findAll();
        }

        String searchKeyword = keyword.trim();

        return paperRepository
            .findByTitleContainingIgnoreCaseOrAuthorsContainingIgnoreCase(
                searchKeyword,
                searchKeyword
            );
    }
}
