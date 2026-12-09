package com.nexusmind.repository;
import com.nexusmind.entity.Paper;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PaperRepository extends JpaRepository<Paper, Long> {
    List<Paper> findTop5ByOrderByCreatedAtDesc();
    List<Paper> findByTitleContainingIgnoreCaseOrAuthorsContainingIgnoreCase(String title, String authors);
}
