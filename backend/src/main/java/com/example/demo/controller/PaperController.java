package com.example.demo.controller;

import com.example.demo.security.services.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/papers")
@CrossOrigin(origins = "*", maxAge = 3600)
public class PaperController {

    private com.example.demo.service.PaperService paperService;

    // Phase 3B: PAPER_DELETED audit entries.
    @Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    @Autowired
    public PaperController(com.example.demo.service.PaperService paperService) {
        this.paperService = paperService;
    }

    // No-arg constructor for reflection-based tests
    public PaperController() {
    }

    // ROLE_USER accounts are strictly READ-ONLY (browse/read only).
    // Registration defaults to ROLE_USER with an optional ROLE_AUTHOR
    // upgrade (see AuthController): Authors upload and manage their own
    // papers, Reviewers/Admins keep their existing permissions.
    // ROLE_REVIEWER is included on the read endpoints: approving a reviewer
    // application grants ROLE_REVIEWER, and reviewers must keep the ability
    // to browse papers (the Review Dashboard itself reads GET /api/papers —
    // without this it fails with 403).
        // Role-aware listing: Phase 1 visibility applied server-side so
    // PENDING/REJECTED papers never reach unauthorized clients.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping
    public ResponseEntity<?> getAll() {
        // Kept no-arg (reflection-based validation tests require a
        // parameterless @GetMapping method), but the current user is still
        // resolved from the security context so role-aware visibility works:
        // Reviewers/Admins must see PENDING/REJECTED papers on their
        // dashboards — passing null here previously hid them.
        return ResponseEntity.ok(paperService.getVisiblePapers(currentUser()));
    }

    private com.example.demo.security.services.UserDetailsImpl currentUser() {
        org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof com.example.demo.security.services.UserDetailsImpl) {
            return (com.example.demo.security.services.UserDetailsImpl) auth.getPrincipal();
        }
        return null;
    }

    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        return ResponseEntity.ok(paperService.getVisibleById(id, me));
    }

    // JSON create endpoint: @Valid triggers bean validation on the DTO
    // (title is @NotBlank) before the service is invoked.
    // Uploading is an Author ability; plain ROLE_USER accounts are strictly
    // read-only. Reviewer/Admin keep their existing permissions.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @PostMapping(consumes = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> upload(@Valid @RequestBody com.example.demo.dto.PaperDTO dto) {
        // JSON payloads cannot carry a document, and a document is mandatory —
        // reject here so the rule cannot be bypassed through API requests.
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message",
                        "A document is mandatory. Submit papers through the upload form with an attached PDF/DOC file."));
    }

    // Multipart upload: stores the uploader (from the JWT), the abstract and
    // the attached document alongside title/pages/status.
    // Authors only — plain ROLE_USER accounts cannot upload (read-only).
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @PostMapping(consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(
            @RequestParam("title") String title,
            @RequestParam(value = "pages", required = false) Integer pages,
            @RequestParam(value = "abstractText", required = false) String abstractText,
            @RequestParam(value = "file", required = false) org.springframework.web.multipart.MultipartFile file,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "keywords", required = false) String keywords,
            @AuthenticationPrincipal UserDetailsImpl me) {
        // DOCUMENT IS MANDATORY: a paper cannot be submitted without an
        // attached file — enforced here so it cannot be bypassed via API calls.
        if (file == null || file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "A document is required. Please attach a PDF or DOC file."));
        }
        com.example.demo.dto.PaperDTO dto = new com.example.demo.dto.PaperDTO();
        dto.setTitle(title);
        dto.setPages(pages);
        if (title == null || title.trim().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Title is required"));
        }
        String author = (me != null && me.getUser() != null) ? me.getUser().getUsername() : null;
        com.example.demo.model.Paper created = paperService.create(dto, author, abstractText, file, categoryId, keywords);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // Editing: plain ROLE_USER accounts can never edit papers. Authors may
    // edit only the papers they uploaded themselves (server-side ownership
    // check); Admin keeps full rights. Reviewers do NOT edit paper content —
    // they only control review status/remarks (Phase 1 rule).
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @Valid @RequestBody com.example.demo.dto.PaperDTO dto,
            @AuthenticationPrincipal UserDetailsImpl me) {
        boolean privileged = me != null && me.getAuthorities().stream().anyMatch(
                a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!privileged) {
            String myName = (me != null && me.getUser() != null) ? me.getUser().getUsername() : null;
            com.example.demo.model.Paper paper = paperService.getById(id);
            if (myName == null || paper.getAuthor() == null || !paper.getAuthor().equals(myName)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("message", "You can only edit papers you uploaded"));
            }
        }
        paperService.update(id, dto);
        return ResponseEntity.ok("Paper updated successfully");
    }

    // Deleting a paper: admins may remove any paper; authors and reviewers
    // may only delete papers they uploaded themselves. Plain ROLE_USER
    // accounts are strictly read-only and can never delete.
    // The ownership check lives here, on the server, so the rule cannot be
    // bypassed by calling the API directly.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        com.example.demo.model.Paper paper = paperService.getById(id);
        boolean isAdmin = me != null && me.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String myName = (me != null && me.getUser() != null) ? me.getUser().getUsername() : null;
        if (!isAdmin && (myName == null || paper.getAuthor() == null || !paper.getAuthor().equals(myName))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "You can only delete papers you uploaded"));
        }
        paperService.delete(id);
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.PAPER_DELETED,
                    myName, "PAPER", id, "Paper deleted: " + paper.getTitle());
        }
        return ResponseEntity.ok("Paper deleted successfully");
    }

    // Streams the attached document for inline viewing (PDF) or download.
    // Same Phase 1 visibility as the paper itself.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping("/{id}/file")
    public ResponseEntity<byte[]> getFile(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        com.example.demo.model.Paper paper = paperService.getVisibleById(id, me);
        if (paper.getFileData() == null || paper.getFileData().length == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        String type = paper.getFileType() != null ? paper.getFileType() : "application/octet-stream";
        String fileName = paper.getFileName() != null ? paper.getFileName().replace("\"", "") : "document";
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, type)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + fileName + "\"")
                .body(paper.getFileData());
    }

    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping("/by-title/{title}")
    public ResponseEntity<?> byTitle(@PathVariable String title, @AuthenticationPrincipal UserDetailsImpl me) {
        return ResponseEntity.ok(paperService.findByTitleVisible(title, me));
    }

    // Phase 3C: backend-driven search + filters. Visibility rules are applied
    // server-side (a regular User only ever receives APPROVED results).
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping("/search")
    public ResponseEntity<?> search(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "category", required = false) Long category,
            @RequestParam(value = "author", required = false) String author,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @AuthenticationPrincipal UserDetailsImpl me) {
        return ResponseEntity.ok(paperService.searchVisible(q, category, author, from, to, me, page, size));
    }

    // Phase 3A: revise & resubmit — only the original Author (or Admin), only
    // a REJECTED paper, revised document mandatory. Returns the paper to
    // PENDING and re-enters the Phase 1 review flow.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_ADMIN')")
    @PostMapping(value = "/{id}/revise", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> revise(
            @PathVariable Long id,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "abstractText", required = false) String abstractText,
            @RequestParam(value = "keywords", required = false) String keywords,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "file", required = false) org.springframework.web.multipart.MultipartFile file,
            @AuthenticationPrincipal UserDetailsImpl me) {
        com.example.demo.model.Paper saved = paperService.revise(id, me, title, abstractText, keywords, categoryId, file);
        return ResponseEntity.ok(saved);
    }
}