package com.example.demo.repository;

import com.example.demo.model.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Class name keeps the historical typo so existing imports keep working.
public interface BookmarkRepsitory extends JpaRepository<Bookmark, Long> {

    List<Bookmark> findByUsernameOrderByCreatedAtDesc(String username);

    List<Bookmark> findByUsernameAndPaperId(String username, Long paperId);

    boolean existsByUsernameAndPaperId(String username, Long paperId);

    void deleteByUsernameAndPaperId(String username, Long paperId);
}


