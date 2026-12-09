package edu.nexusmind.paper;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaperRepository extends JpaRepository<Paper, Long> {
    @Query("""
            select new edu.nexusmind.paper.PaperSummary(p.id, p.title, p.uploadedAt)
            from Paper p order by p.uploadedAt desc, p.id desc
            """)
    List<PaperSummary> listSummaries();

    @Query("""
            select new edu.nexusmind.paper.PaperSummary(p.id, p.title, p.uploadedAt)
            from Paper p where lower(cast(p.extractedText as string)) like :pattern escape '!'
            order by p.uploadedAt desc, p.id desc
            """)
    List<PaperSummary> searchText(@Param("pattern") String pattern);

    @Query("select p.storageKey from Paper p where p.id = :id")
    Optional<String> findStorageKey(@Param("id") long id);
}
