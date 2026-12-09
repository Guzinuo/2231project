
package com.nexusmind.repository;

import com.nexusmind.entity.Note;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    // Fetch Note and its associated Paper together
    @EntityGraph(attributePaths = {"paper"})
    List<Note> findTop5ByOrderByUpdatedAtDesc();

    // Search notes by title
    List<Note> findByTitleContainingIgnoreCase(String title);
}
