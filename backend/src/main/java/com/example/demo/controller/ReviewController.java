package com.example.demo.controller;

import com.example.demo.model.Review;
import com.example.demo.security.services.UserDetailsImpl;
import com.example.demo.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/reviews")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ReviewController {

    private final ReviewService reviewService;

    @Autowired
    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // POST /reviews { "paperId": 3, "decision": "APPROVED" | "REJECTED", "remark": "..." }
    // Only reviewers and admins can record review decisions.
    @PreAuthorize("hasAnyAuthority('ROLE_REVIEWER', 'ROLE_ADMIN')")
    @PostMapping
    public ResponseEntity<?> create(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetailsImpl me) {
        Long paperId = null;
        Object rawId = body == null ? null : body.get("paperId");
        try {
            paperId = rawId == null ? null : Long.valueOf(String.valueOf(rawId));
        } catch (NumberFormatException e) {
            paperId = null;
        }
        String decision = (body == null || body.get("decision") == null)
                ? null : String.valueOf(body.get("decision"));
        String remark = (body == null || body.get("remark") == null)
                ? null : String.valueOf(body.get("remark"));
        String reviewer = (me != null && me.getUser() != null) ? me.getUser().getUsername() : "reviewer";

        Review saved = reviewService.create(paperId, decision, remark, reviewer);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
    }

    // GET /reviews or /reviews?paperId=3 — review history (with remarks).
    @GetMapping
    public ResponseEntity<?> list(@RequestParam(required = false) Long paperId) {
        List<Review> reviews = (paperId == null)
                ? reviewService.listAll()
                : reviewService.listByPaper(paperId);
        return ResponseEntity.ok(reviews.stream().map(this::toDto).collect(Collectors.toList()));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_REVIEWER', 'ROLE_ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return ResponseEntity.ok("Review deleted");
    }

    // Stable JSON shape for the frontend.
    private Map<String, Object> toDto(Review r) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", r.getId());
        dto.put("paperId", r.getPaperId());
        dto.put("reviewer", r.getReviewer());
        dto.put("decision", r.getDecision());
        dto.put("remark", r.getRemark());
        dto.put("createdAt", r.getCreatedAt());
        return dto;
    }
}


