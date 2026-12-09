
package com.nexusmind.service;

import com.nexusmind.entity.Paper;
import com.nexusmind.repository.PaperRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaperServiceTest {

    @Mock
    private PaperRepository paperRepository;

    @InjectMocks
    private PaperService paperService;

    @Test
    void testAddPaper() {

        Paper paper = new Paper(
            "Test Paper",
            "Test Author",
            "Test Journal",
            2025
        );

        when(paperRepository.save(any(Paper.class)))
            .thenReturn(paper);

        Paper result = paperService.addPaper(
            "Test Paper",
            "Test Author",
            "Test Journal",
            2025
        );

        assertNotNull(result);
        assertEquals("Test Paper", result.getTitle());
        assertEquals("Test Author", result.getAuthors());

        verify(paperRepository, times(1))
            .save(any(Paper.class));
    }

    @Test
    void testGetAllPapers() {

        when(paperRepository.findAll())
            .thenReturn(List.of(
                new Paper("Paper A", "Author A", "Journal A", 2024),
                new Paper("Paper B", "Author B", "Journal B", 2025)
            ));

        List<Paper> result = paperService.getAllPapers();

        assertEquals(2, result.size());
    }

    @Test
    void testGetPaperById() {

        Paper paper = new Paper(
            "Test Paper", "Author", "Journal", 2025
        );

        when(paperRepository.findById(1L))
            .thenReturn(Optional.of(paper));

        Optional<Paper> result =
            paperService.getPaperById(1L);

        assertTrue(result.isPresent());
        assertEquals("Test Paper", result.get().getTitle());
    }

    @Test
    void testSearchPapers() {

        Paper paper = new Paper(
            "Machine Learning",
            "Smith",
            "Journal",
            2024
        );

        when(paperRepository
            .findByTitleContainingIgnoreCaseOrAuthorsContainingIgnoreCase(
                "Machine", "Machine"
            ))
            .thenReturn(List.of(paper));

        List<Paper> result =
            paperService.searchPapers("Machine");

        assertEquals(1, result.size());
        assertEquals("Machine Learning", result.get(0).getTitle());
    }
}

