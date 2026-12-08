package com.example.demo.service;

import com.example.demo.model.Category;
import com.example.demo.model.ERole;
import com.example.demo.model.Paper;
import com.example.demo.model.PaperStatus;
import com.example.demo.repository.CategoryRepository;
import com.example.demo.repository.PaperRepository;
import com.example.demo.security.services.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PaperService {

    private PaperRepository paperRepository;
    private CategoryRepository categoryRepository;

    // Phase 2: server-side notifications (setter-injected so the no-arg
    // reflection path stays valid; null-guarded at every fire point).
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.NotificationService notificationService;

    // Phase 3B: immutable audit entries (null-guarded, setter-injected).
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    @Autowired
    public PaperService(PaperRepository paperRepository, CategoryRepository categoryRepository) {
        this.paperRepository = paperRepository;
        this.categoryRepository = categoryRepository;
    }

    // No-arg constructor for reflection-based tests
    public PaperService() {
    }

    public java.util.List<com.example.demo.model.Paper> getAll() {
        return paperRepository.findAll();
    }

    public com.example.demo.model.Paper getById(Long id) {
        return paperRepository.findById(id)
                .orElseThrow(() -> new com.example.demo.exception.PaperNotFoundException("AI record was not found"));
    }

    public void delete(Long id) {
        paperRepository.deleteById(id);
    }

    public void update(Long id, com.example.demo.dto.PaperDTO dto) {
        com.example.demo.model.Paper paper = getById(id);
        paper.setTitle(dto.getTitle());
        paperRepository.save(paper);
    }

    public com.example.demo.model.Paper create(com.example.demo.dto.PaperDTO dto) {
        return create(dto, null, null, null, dto != null ? dto.getCategoryId() : null, null);
    }

    // Full creation path: uploader, abstract, the MANDATORY attached document,
    // the MANDATORY selected category, optional keywords. New papers start
    // PENDING (private) at version 1.
    public com.example.demo.model.Paper create(
            com.example.demo.dto.PaperDTO dto,
            String author,
            String abstractText,
            org.springframework.web.multipart.MultipartFile file,
            Long categoryId,
            String keywords) {
        // Validation on create: a paper can never be saved without a title.
        validateOnCreate(dto);
        // DOCUMENT IS MANDATORY (defense in depth — the controller checks too):
        // no paper is stored without its attached file.
        if (file == null || file.isEmpty()) {
            throw new jakarta.validation.ValidationException(
                    "A document is required. Every paper must include an attached PDF/DOC file.");
        }
        // CATEGORY IS MANDATORY and must reference a real category row.
        if (categoryId == null) {
            throw new jakarta.validation.ValidationException("Category is required. Please select a category.");
        }
        com.example.demo.model.Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new jakarta.validation.ValidationException("Selected category was not found"));
        com.example.demo.model.Paper p = new com.example.demo.model.Paper();
        p.setTitle(dto.getTitle());
        p.setPages(dto.getPages() != null ? dto.getPages() : 0);
        p.setStatus(PaperStatus.PENDING);
        p.setVersion(1);
        p.setAuthor(author);
        p.setAbstractText(abstractText);
        p.setKeywords(keywords);
        p.setUploadedAt(java.time.LocalDateTime.now().toString());
        p.setCategory(category);
        try {
            p.setFileName(file.getOriginalFilename());
            p.setFileType(file.getContentType());
            p.setFileData(file.getBytes());
        } catch (java.io.IOException e) {
            throw new RuntimeException("Could not read the uploaded document", e);
        }
        com.example.demo.model.Paper saved = paperRepository.save(p);

        // Phase 2: one notification per real event, fired server-side. Admins
        // learn about the submission; every Reviewer's queue just grew.
        if (notificationService != null) {
            notificationService.notifyRole(ERole.ROLE_ADMIN,
                    com.example.demo.model.NotificationType.PAPER_SUBMITTED,
                    "New paper submitted",
                    saved.getTitle() + " was submitted by " + (author != null ? author : "an author")
                            + " and is awaiting review.",
                    saved.getId());
            notificationService.notifyRole(ERole.ROLE_REVIEWER,
                    com.example.demo.model.NotificationType.REVIEWER_QUEUE_UPDATED,
                    "Reviewer queue updated",
                    saved.getTitle() + " entered the review queue.",
                    saved.getId());
        }
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.PAPER_SUBMITTED,
                    author, "PAPER", saved.getId(), "Paper submitted: " + saved.getTitle());
        }
        return saved;
    }

    public java.util.List<com.example.demo.model.Paper> findByTitle(String title) {
        return paperRepository.findByTitle(title);
    }

    // ── Phase 1 visibility model ──────────────────────────────────────────
    // PENDING: submitting author, reviewers, admins.
    // APPROVED: everyone.
    // REJECTED: submitting author, the reviewing reviewer, admins.
    public boolean canView(com.example.demo.model.Paper paper, UserDetailsImpl me) {
        if (me == null || me.getUser() == null) {
            return paper.getStatus() == PaperStatus.APPROVED;
        }
        ERole role = me.getUser().getRole();
        String username = me.getUser().getUsername();
        if (role == ERole.ROLE_ADMIN) {
            return true;
        }
        if (paper.getStatus() == PaperStatus.APPROVED) {
            return true;
        }
        boolean owner = username != null && username.equals(paper.getAuthor());
        if (role == ERole.ROLE_REVIEWER) {
            if (paper.getStatus() == PaperStatus.PENDING) {
                return true;
            }
            // REJECTED: the reviewing reviewer (or the author, handled below).
            return owner || username.equals(paper.getReviewedBy());
        }
        // ROLE_AUTHOR / ROLE_USER: only their own private papers.
        return owner;
    }

    // Role-aware listing used by GET /api/papers.
    public java.util.List<com.example.demo.model.Paper> getVisiblePapers(UserDetailsImpl me) {
        if (me == null || me.getUser() == null) {
            return paperRepository.findByStatus(PaperStatus.APPROVED);
        }
        ERole role = me.getUser().getRole();
        String username = me.getUser().getUsername();
        switch (role) {
            case ROLE_ADMIN:
                return paperRepository.findAll();
            case ROLE_REVIEWER:
                return paperRepository.findVisibleToReviewer(username);
            case ROLE_AUTHOR:
                return paperRepository.findVisibleToAuthor(username);
            default:
                return paperRepository.findByStatus(PaperStatus.APPROVED);
        }
    }

    // Load a paper enforcing Phase 1 visibility — 403 when not permitted.
    public com.example.demo.model.Paper getVisibleById(Long id, UserDetailsImpl me) {
        com.example.demo.model.Paper paper = getById(id);
        if (!canView(paper, me)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You do not have access to this paper");
        }
        return paper;
    }

    // Title lookup with the same visibility filter applied to every result.
    public java.util.List<com.example.demo.model.Paper> findByTitleVisible(String title, UserDetailsImpl me) {
        java.util.List<com.example.demo.model.Paper> result = new java.util.ArrayList<>();
        for (com.example.demo.model.Paper p : paperRepository.findByTitle(title)) {
            if (canView(p, me)) {
                result.add(p);
            }
        }
        return result;
    }

    // Phase 3A: revise & resubmit — only the original Author (or an Admin)
    // may revise, and only a REJECTED paper may re-enter review. Bumps the
    // version, replaces the document, resets status to PENDING, keeps the
    // prior rejection remarks on the paper for the new review pass.
    public com.example.demo.model.Paper revise(
            Long id,
            UserDetailsImpl me,
            String title,
            String abstractText,
            String keywords,
            Long categoryId,
            org.springframework.web.multipart.MultipartFile file) {
        com.example.demo.model.Paper paper = getById(id);
        boolean admin = me != null && me.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String username = (me != null && me.getUser() != null) ? me.getUser().getUsername() : null;
        if (!admin && (username == null || !username.equals(paper.getAuthor()))) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Only the original author can revise this paper");
        }
        if (paper.getStatus() != PaperStatus.REJECTED) {
            throw new jakarta.validation.ValidationException(
                    "Only rejected papers can be revised and resubmitted");
        }
        if (file == null || file.isEmpty()) {
            throw new jakarta.validation.ValidationException(
                    "A revised document is required. Please attach a PDF/DOC file.");
        }
        if (title != null && !title.trim().isEmpty()) {
            paper.setTitle(title.trim());
        }
        if (abstractText != null) {
            paper.setAbstractText(abstractText);
        }
        if (keywords != null) {
            paper.setKeywords(keywords.trim().isEmpty() ? null : keywords.trim());
        }
        if (categoryId != null) {
            com.example.demo.model.Category category = categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new jakarta.validation.ValidationException("Selected category was not found"));
            paper.setCategory(category);
        }
        try {
            paper.setFileName(file.getOriginalFilename());
            paper.setFileType(file.getContentType());
            paper.setFileData(file.getBytes());
        } catch (java.io.IOException e) {
            throw new RuntimeException("Could not read the revised document", e);
        }
        paper.setStatus(PaperStatus.PENDING);
        paper.setVersion((paper.getVersion() == null ? 1 : paper.getVersion()) + 1);
        paper.setUploadedAt(java.time.LocalDateTime.now().toString());
        com.example.demo.model.Paper saved = paperRepository.save(paper);

        if (notificationService != null) {
            // The reviewer who previously reviewed it re-enters their queue.
            notificationService.notifyUsername(paper.getReviewedBy(),
                    com.example.demo.model.NotificationType.PAPER_RESUBMITTED,
                    "Paper resubmitted for review",
                    "\"" + saved.getTitle() + "\" was revised to version " + saved.getVersion()
                            + " by " + username + " and awaits a new decision.",
                    saved.getId());
        }
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.PAPER_REVISED,
                    username, "PAPER", saved.getId(),
                    "Paper revised to version " + saved.getVersion() + ": " + saved.getTitle());
        }
        return saved;
    }

    // Phase 3C: backend search with Phase 1 visibility applied to every
    // result, then manual pagination over the authorized subset.
    public java.util.Map<String, Object> searchVisible(
            String q, Long categoryId, String author, String from, String to,
            UserDetailsImpl me, int page, int size) {
        String query = (q == null || q.trim().isEmpty()) ? null : q.trim().toLowerCase();
        String authorFilter = (author == null || author.trim().isEmpty()) ? null : author.trim().toLowerCase();
        String fromIso = (from == null || from.isEmpty()) ? null : from;
        String toIso = (to == null || to.isEmpty()) ? null : to;
        org.springframework.data.domain.Page<com.example.demo.model.Paper> candidates =
                paperRepository.searchPapers(query, categoryId, authorFilter, fromIso, toIso,
                        org.springframework.data.domain.PageRequest.of(0, 500));
        java.util.List<com.example.demo.model.Paper> visible = new java.util.ArrayList<>();
        for (com.example.demo.model.Paper p : candidates.getContent()) {
            if (canView(p, me)) {
                visible.add(p);
            }
        }
        int safeSize = Math.min(Math.max(size, 1), 50);
        int safePage = Math.max(page, 0);
        int total = visible.size();
        int fromIdx = Math.min(safePage * safeSize, total);
        int toIdx = Math.min(fromIdx + safeSize, total);
        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("content", visible.subList(fromIdx, toIdx));
        body.put("totalElements", total);
        body.put("page", safePage);
        body.put("size", safeSize);
        return body;
    }

    // Shared create validation: rejects missing/blank titles before anything
    // touches the database (works even on a no-arg-constructed instance).
    private void validateOnCreate(com.example.demo.dto.PaperDTO dto) {
        if (dto == null) {
            throw new jakarta.validation.ValidationException("Paper payload is required");
        }
        if (dto.getTitle() == null || dto.getTitle().trim().isEmpty()) {
            throw new jakarta.validation.ValidationException("Title is required");
        }
    }
}