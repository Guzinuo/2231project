
package com.nexusmind.repository;

import com.nexusmind.entity.NoteLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteLinkRepository
        extends JpaRepository<NoteLink, Long> {

    List<NoteLink> findBySourceNote_Id(Long noteId);

    List<NoteLink> findByTargetNote_Id(Long noteId);

    boolean existsBySourceNote_IdAndTargetNote_Id(
        Long sourceNoteId,
        Long targetNoteId
    );
}

