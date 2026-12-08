package com.example.demo.repository;

import com.example.demo.model.Paper;
import com.example.demo.model.PaperStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PaperRepository extends JpaRepository<Paper, Long> {

    List<Paper> findByTitle(String title);

    List<Paper> findByStatus(PaperStatus status);

    List<Paper> findByAuthorOrderByIdDesc(String author);

    List<Paper> findByAuthorAndStatusOrderByIdDesc(
            String author,
            PaperStatus status
    );

    // Author listing:
    // APPROVED papers from everyone + all of their own papers.
    @Query("""
        SELECT p
        FROM Paper p
        WHERE p.status = com.example.demo.model.PaperStatus.APPROVED
           OR p.author = :username
        ORDER BY p.id DESC
    """)
    List<Paper> findVisibleToAuthor(
            @Param("username") String username
    );

    // Reviewer listing:
    // APPROVED + PENDING papers + papers reviewed by the current reviewer.
    @Query("""
        SELECT p
        FROM Paper p
        WHERE p.status <> com.example.demo.model.PaperStatus.REJECTED
           OR p.reviewedBy = :username
        ORDER BY p.id DESC
    """)
    List<Paper> findVisibleToReviewer(
            @Param("username") String username
    );

    /*
     * Backend paper search.
     *
     * IMPORTANT:
     * The query intentionally does NOT use LOWER(:q) or LOWER(:author).
     * Hibernate 6.4.4 is rejecting LOWER() when applied directly to
     * the String parameters.
     *
     * The service should lowercase q and author before calling this method.
     *
     * uploadedAt is a String in Paper, so from/to remain String.
     */
    @Query("""
        SELECT p
        FROM Paper p
        WHERE
            (
                :q IS NULL
                OR :q = ''
                OR LOWER(p.title) LIKE CONCAT('%', :q, '%')
                OR CAST(p.abstractText AS string) LIKE CONCAT('%', :q, '%')
                OR LOWER(COALESCE(p.keywords, '')) LIKE CONCAT('%', :q, '%')
                OR LOWER(COALESCE(p.author, '')) LIKE CONCAT('%', :q, '%')
            )
            AND (
                :categoryId IS NULL
                OR p.category.id = :categoryId
            )
            AND (
                :author IS NULL
                OR :author = ''
                OR LOWER(COALESCE(p.author, '')) LIKE CONCAT('%', :author, '%')
            )
            AND (
                :from IS NULL
                OR :from = ''
                OR p.uploadedAt >= :from
            )
            AND (
                :to IS NULL
                OR :to = ''
                OR p.uploadedAt <= :to
            )
        ORDER BY p.id DESC
    """)
    Page<Paper> searchPapers(
            @Param("q") String q,
            @Param("categoryId") Long categoryId,
            @Param("author") String author,
            @Param("from") String from,
            @Param("to") String to,
            Pageable pageable
    );
}