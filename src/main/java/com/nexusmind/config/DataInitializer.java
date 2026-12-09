
package com.nexusmind.config;

import com.nexusmind.entity.Note;
import com.nexusmind.entity.NoteLink;
import com.nexusmind.entity.Paper;
import com.nexusmind.repository.NoteLinkRepository;
import com.nexusmind.repository.NoteRepository;
import com.nexusmind.repository.PaperRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner loadDemoData(
            PaperRepository papers,
            NoteRepository notes,
            NoteLinkRepository links) {

        return args -> initializeData(papers, notes, links);
    }

    @Transactional
    public void initializeData(
            PaperRepository papers,
            NoteRepository notes,
            NoteLinkRepository links) {

        if (papers.count() > 0 || notes.count() > 0) {
            return;
        }

        Paper p1 = papers.save(new Paper(
            "A Survey of Machine Learning",
            "J. Smith et al.",
            "Journal of Computing",
            2024
        ));

        Paper p2 = papers.save(new Paper(
            "Knowledge Graphs in Research",
            "A. Chen",
            "Information Systems",
            2023
        ));

        Note n1 = notes.save(new Note(
            "Machine Learning Overview",
            "# Machine Learning Overview\n\nA starting note about supervised and unsupervised learning.",
            p1
        ));

        Note n2 = notes.save(new Note(
            "Knowledge Graph Concepts",
            "# Knowledge Graph Concepts\n\nNodes represent entities; edges represent relationships.",
            p2
        ));

        if (!links.existsBySourceNote_IdAndTargetNote_Id(
                n1.getId(), n2.getId())) {
            links.save(new NoteLink(n1, n2));
        }
    }
}
