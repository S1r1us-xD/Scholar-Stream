package com.example.demo.controller;

import com.example.demo.exception.PaperNotFoundException;
import com.example.demo.model.Bookmark;
import com.example.demo.model.Paper;
import com.example.demo.repository.BookmarkRepsitory;
import com.example.demo.repository.PaperRepository;
import com.example.demo.security.services.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/bookmarks")
@CrossOrigin(origins = "*", maxAge = 3600)
public class BookmarkController {

    private final BookmarkRepsitory bookmarkRepository;
    private final PaperRepository paperRepository;

    @Autowired
    public BookmarkController(BookmarkRepsitory bookmarkRepository, PaperRepository paperRepository) {
        this.bookmarkRepository = bookmarkRepository;
        this.paperRepository = paperRepository;
    }

    // The bookmark always belongs to the logged-in user (from the JWT).
    private String currentUser(UserDetailsImpl me) {
        return (me != null && me.getUser() != null) ? me.getUser().getUsername() : null;
    }

    // POST /bookmarks { "paperId": 5 } — bookmark a paper for the current user.
    // The legacy client also posts a "username" field; it is ignored on purpose.
    @PostMapping
    public ResponseEntity<?> add(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetailsImpl me) {
        String username = currentUser(me);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Login required to bookmark papers"));
        }
        Object rawId = body == null ? null : body.get("paperId");
        Long paperId;
        try {
            paperId = rawId == null ? null : Long.valueOf(String.valueOf(rawId));
        } catch (NumberFormatException e) {
            paperId = null;
        }
        if (paperId == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "paperId is required"));
        }
        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new PaperNotFoundException("Paper was not found"));

        // Idempotent: bookmarking the same paper twice keeps a single row.
        if (bookmarkRepository.existsByUsernameAndPaperId(username, paperId)) {
            return ResponseEntity.ok(Map.of("message", "Paper already bookmarked", "bookmarked", true));
        }
        Bookmark bookmark = new Bookmark();
        bookmark.setUsername(username);
        bookmark.setPaperId(paper.getId());
        bookmark.setCreatedAt(LocalDateTime.now());
        bookmarkRepository.save(bookmark);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Paper bookmarked", "bookmarked", true));
    }

    // DELETE /bookmarks/{paperId} — remove the current user's bookmark.
    @DeleteMapping("/{paperId}")
    @Transactional
    public ResponseEntity<?> remove(
            @PathVariable Long paperId,
            @AuthenticationPrincipal UserDetailsImpl me) {
        String username = currentUser(me);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Login required"));
        }
        bookmarkRepository.deleteByUsernameAndPaperId(username, paperId);
        return ResponseEntity.ok(Map.of("message", "Bookmark removed", "bookmarked", false));
    }

    // GET /bookmarks/ids — the paper ids the current user has bookmarked
    // (used by the details page to render the toggle state).
    @GetMapping("/ids")
    public ResponseEntity<?> ids(@AuthenticationPrincipal UserDetailsImpl me) {
        String username = currentUser(me);
        if (username == null) {
            return ResponseEntity.ok(List.of());
        }
        List<Long> ids = bookmarkRepository.findByUsernameOrderByCreatedAtDesc(username)
                .stream()
                .map(Bookmark::getPaperId)
                .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(ids);
    }

    // GET /bookmarks — the current user's bookmarks including paper titles.
    @GetMapping
    public ResponseEntity<?> list(@AuthenticationPrincipal UserDetailsImpl me) {
        String username = currentUser(me);
        if (username == null) {
            return ResponseEntity.ok(List.of());
        }
        List<Map<String, Object>> result = bookmarkRepository
                .findByUsernameOrderByCreatedAtDesc(username)
                .stream()
                .map(b -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("id", b.getId());
                    item.put("paperId", b.getPaperId());
                    item.put("createdAt", b.getCreatedAt());
                    paperRepository.findById(b.getPaperId()).ifPresent(
                            p -> item.put("title", p.getTitle()));
                    return item;
                })
                .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(result);
    }
}


