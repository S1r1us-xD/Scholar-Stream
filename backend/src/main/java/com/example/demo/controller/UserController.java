package com.example.demo.controller;

import com.example.demo.model.ERole;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.services.UserDetailsImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = "*", maxAge = 3600)
public class UserController {

    private final UserRepository userRepository;

    // Phase 3D: serves public profiles with APPROVED papers only.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.repository.PaperRepository paperRepository;

    // Phase 2: admins are alerted on new reviewer applications.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.NotificationService notificationService;

    // Phase 3B: reviewer-application audit entries.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // Profile of the currently logged-in user (real role + reviewer status).
    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal UserDetailsImpl me) {
        User user = userRepository.findByEmail(me.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "username", user.getUsername(),
                "email", user.getEmail(),
                "role", user.getRole().name(),
                "bio", user.getBio() == null ? "" : user.getBio(),
                "reviewerRequestStatus", normalize(user.getReviewerRequestStatus())
        ));
    }

    // Submit a reviewer application — stored in the database, replacing the
    // old localStorage-only flow the admin could never actually see.
    // An application is only accepted WITH the required professional details:
    // motivation (why reviewer access is needed) and experience. An optional
    // proof document (CV, certificates) is stored for Admin evaluation only.
    @PostMapping(value = "/reviewer-application", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> applyForReviewer(
            @AuthenticationPrincipal UserDetailsImpl me,
            @RequestParam("motivation") String motivation,
            @RequestParam("experience") String experience,
            @RequestParam(value = "expertise", required = false) String expertise,
            @RequestParam(value = "proofFile", required = false) org.springframework.web.multipart.MultipartFile proofFile) {
        User user = userRepository.findByEmail(me.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        if (user.getRole() == ERole.ROLE_REVIEWER || user.getRole() == ERole.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "You already have the Reviewer role"));
        }
        if ("PENDING".equals(normalize(user.getReviewerRequestStatus()))) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Your application is already pending admin approval"));
        }
        if (motivation == null || motivation.trim().length() < 30
                || experience == null || experience.trim().length() < 30) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message",
                            "A reviewer application needs your motivation and your experience (at least 30 characters each)."));
        }
        user.setReviewerRequestStatus("PENDING");
        user.setReviewerMotivation(motivation.trim());
        user.setReviewerExperience(experience.trim());
        user.setReviewerExpertise(expertise != null && !expertise.trim().isEmpty() ? expertise.trim() : null);
        user.setReviewerAppliedAt(java.time.LocalDateTime.now().toString());
        if (proofFile != null && !proofFile.isEmpty()) {
            if (proofFile.getSize() > 5L * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("message", "Proof document is too large. Maximum size is 5 MB."));
            }
            try {
                user.setReviewerProofFileData(proofFile.getBytes());
                user.setReviewerProofFileName(proofFile.getOriginalFilename());
                user.setReviewerProofFileType(proofFile.getContentType());
            } catch (java.io.IOException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("message", "Could not read the proof document. Please try again."));
            }
        }
        userRepository.save(user);
        if (notificationService != null) {
            notificationService.notifyRole(com.example.demo.model.ERole.ROLE_ADMIN,
                    com.example.demo.model.NotificationType.REVIEWER_APPLICATION_SUBMITTED,
                    "New reviewer application",
                    user.getUsername() + " submitted a reviewer application (motivation, experience"
                            + (user.getReviewerProofFileName() != null ? " and proof document" : "")
                            + ") and awaits your decision.",
                    user.getId());
        }
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.REVIEWER_APPLICATION_SUBMITTED,
                    user.getUsername(), "USER", user.getId(),
                    "Reviewer application submitted by " + user.getUsername());
        }
        return ResponseEntity.ok(Map.of(
                "message", "Reviewer application submitted! An Admin will evaluate your motivation, experience and proof.",
                "reviewerRequestStatus", "PENDING"
        ));
    }

    // NULL columns in existing rows are treated as "no application".
    static String normalize(String status) {
        return status == null ? "NONE" : status;
    }

    // ── Phase 3D: Public Author Profiles ────────────────────────────────
    // Safe fields ONLY: name/username, bio, expertise and the user's APPROVED
    // papers (+ count). Never exposed: email, role, pending/rejected papers,
    // reviewer remarks, reviewer applications. Backend-enforced filtering.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPaperRepository(com.example.demo.repository.PaperRepository paperRepository) {
        this.paperRepository = paperRepository;
    }

    private Map<String, Object> publicProfileDto(User user) {
        Map<String, Object> dto = new java.util.LinkedHashMap<>();
        dto.put("id", user.getId());
        dto.put("username", user.getUsername());
        dto.put("fullName", user.getFullName());
        dto.put("bio", user.getBio());
        // Expertise is only published once an application was approved —
        // private application details are never leaked.
        boolean approvedExpertise = "APPROVED".equals(normalize(user.getReviewerRequestStatus()));
        dto.put("expertise", approvedExpertise ? user.getReviewerExpertise() : null);
        java.util.List<Map<String, Object>> papers = new java.util.ArrayList<>();
        if (paperRepository != null) {
            for (com.example.demo.model.Paper p : paperRepository
                    .findByStatus(com.example.demo.model.PaperStatus.APPROVED)) {
                if (user.getUsername() != null && user.getUsername().equals(p.getAuthor())) {
                    Map<String, Object> pd = new java.util.LinkedHashMap<>();
                    pd.put("id", p.getId());
                    pd.put("title", p.getTitle());
                    pd.put("category", p.getCategory() != null ? p.getCategory().getName() : null);
                    pd.put("uploadedAt", p.getUploadedAt());
                    papers.add(pd);
                }
            }
        }
        dto.put("publishedCount", papers.size());
        dto.put("papers", papers);
        return dto;
    }

    // GET /users/{id}/public-profile — any authenticated role may view.
    @org.springframework.web.bind.annotation.GetMapping("/{id}/public-profile")
    public ResponseEntity<?> publicProfileById(@org.springframework.web.bind.annotation.PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        return ResponseEntity.ok(publicProfileDto(user));
    }

    // GET /users/by-username/{username}/public-profile — papers carry the
    // author's username (not id), so the frontend deep-links via username.
    @org.springframework.web.bind.annotation.GetMapping("/by-username/{username}/public-profile")
    public ResponseEntity<?> publicProfileByUsername(
            @org.springframework.web.bind.annotation.PathVariable String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        return ResponseEntity.ok(publicProfileDto(user));
    }

    // PUT /users/me/bio — only the profile OWNER edits their own profile
    // (recipient resolved from the JWT, never from the request body).
    @org.springframework.web.bind.annotation.PutMapping("/me/bio")
    public ResponseEntity<?> updateBio(
            @AuthenticationPrincipal UserDetailsImpl me,
            @org.springframework.web.bind.annotation.RequestBody Map<String, String> body) {
        User user = userRepository.findByEmail(me.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        String bio = body == null ? null : body.get("bio");
        user.setBio(bio != null && !bio.isBlank() ? bio.trim() : null);
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated", "bio", user.getBio() == null ? "" : user.getBio()));
    }
}
