package com.nexusmind.notes;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DeletedNoteRepository extends JpaRepository<DeletedNote, Long> {
    List<DeletedNote> findByExpiresAtAfterOrderByDeletedAtDesc(Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DeletedNote d where d.id = :id")
    Optional<DeletedNote> findForRestore(@Param("id") Long id);

    @Modifying
    @Query("delete from DeletedNote d where d.expiresAt <= :now")
    int purgeExpired(@Param("now") Instant now);
}
