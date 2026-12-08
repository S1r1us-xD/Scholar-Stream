package com.example.demo.controller;

import com.example.demo.model.ERole;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.services.UserDetailsImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AdminController {

    private final UserRepository userRepository;

    // Phase 2: applicants are alerted on application decisions.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.NotificationService notificationService;

    // Phase 3B: immutable audit entries + the Admin-only listing endpoint.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.repository.AuditLogRepository auditLogRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/health")
    public String health() {
        return "ok";
    }

    // ---- User management (everything an admin needs in one place) ----

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/users")
    public ResponseEntity<?> users() {
        List<Map<String, Object>> result = userRepository.findAll().stream()
                .map(AdminController::toMap)
                .toList();
        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        // An admin can never remove their own account.
        if (user.getEmail().equals(me.getUsername())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "You cannot delete your own admin account"));
        }
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User removed successfully"));
    }

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/users/{id}/role")
    public ResponseEntity<?> changeRole(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetailsImpl me) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        ERole newRole;
        try {
            newRole = ERole.valueOf(body.get("role"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "Invalid role. Use ROLE_USER, ROLE_AUTHOR, ROLE_REVIEWER or ROLE_ADMIN"));
        }
        // An admin can never demote their own account — that would lock
        // every admin-only action behind a role that no longer exists.
        if (user.getEmail().equals(me.getUsername()) && newRole != ERole.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "You cannot change your own admin role"));
        }
        user.setRole(newRole);
        if (newRole == ERole.ROLE_REVIEWER) {
            user.setReviewerRequestStatus("APPROVED");
        }
        userRepository.save(user);
        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.USER_ROLE_CHANGED,
                    me.getUsername(), "USER", user.getId(),
                    "Role changed to " + newRole.name() + " for " + user.getUsername());
        }
        return ResponseEntity.ok(Map.of(
                "message", "Role updated to " + newRole.name(),
                "role", newRole.name()
        ));
    }

    // ---- Reviewer applications ----

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/reviewer-requests")
    public ResponseEntity<?> reviewerRequests() {
        List<Map<String, Object>> result = userRepository.findAll().stream()
                .filter(u -> "PENDING".equals(UserController.normalize(u.getReviewerRequestStatus())))
                .map(AdminController::toMap)
                .toList();
        return ResponseEntity.ok(result);
    }

    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/users/{id}/reviewer-request")
    public ResponseEntity<?> decideReviewerRequest(@PathVariable Long id, @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetailsImpl me) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        String status = body.get("status");
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status) && !"PENDING".equals(status)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", "status must be APPROVED, REJECTED or PENDING"));
        }
        user.setReviewerRequestStatus(status);
        if ("APPROVED".equals(status)) {
            // Approving the application grants the Reviewer role.
            user.setRole(ERole.ROLE_REVIEWER);
        }
        userRepository.save(user);
        // Phase 2: the applicant learns about the decision with their account.
        if (notificationService != null) {
            notificationService.notify(user,
                    com.example.demo.model.NotificationType.REVIEWER_APPLICATION_DECISION,
                    "Your reviewer application was " + status.toLowerCase(),
                    "APPROVED".equals(status)
                            ? "Congratulations! You are now a Reviewer on ScholarStream."
                            : "Your reviewer application was rejected. You may apply again from your Profile.",
                    user.getId());
        }
        if (auditService != null) {
            auditService.record("APPROVED".equals(status)
                            ? com.example.demo.model.AuditActionType.REVIEWER_APPLICATION_APPROVED
                            : com.example.demo.model.AuditActionType.REVIEWER_APPLICATION_REJECTED,
                    me != null ? me.getUsername() : "admin", "USER", user.getId(),
                    "Reviewer application " + status.toLowerCase() + " for " + user.getUsername());
        }
        return ResponseEntity.ok(Map.of(
                "message", "APPROVED".equals(status)
                        ? user.getUsername() + " approved as Reviewer"
                        : "Reviewer application " + status.toLowerCase(),
                "reviewerRequestStatus", status
        ));
    }

    // Phase 3B: Admin-only audit log listing — paginated, newest first, with
    // filters for action type, user, entity and date range. Entries are
    // immutable: this endpoint is read-only by design.
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/audit-logs")
    public ResponseEntity<?> auditLogs(
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "user", required = false) String user,
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "targetId", required = false) Long targetId,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        com.example.demo.model.AuditActionType actionEnum = null;
        if (action != null && !action.isBlank()) {
            try {
                actionEnum = com.example.demo.model.AuditActionType.valueOf(action.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("message", "Unknown audit action type: " + action));
            }
        }
        org.springframework.data.domain.Page<com.example.demo.model.AuditLog> result =
                auditLogRepository.search(
                        actionEnum,
                        (user == null || user.isBlank()) ? null : user.trim(),
                        (targetType == null || targetType.isBlank()) ? null : targetType.trim(),
                        targetId,
                        (from == null || from.isBlank()) ? null : from,
                        (to == null || to.isBlank()) ? null : to,
                        org.springframework.data.domain.PageRequest.of(
                                Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        java.util.List<Map<String, Object>> content = result.getContent().stream()
                .map(a -> {
                    Map<String, Object> dto = new java.util.LinkedHashMap<>();
                    dto.put("id", a.getId());
                    dto.put("actionType", a.getActionType().name());
                    dto.put("performedBy", a.getPerformedBy());
                    dto.put("targetType", a.getTargetType());
                    dto.put("targetEntityId", a.getTargetEntityId());
                    dto.put("description", a.getDescription());
                    dto.put("createdAt", a.getCreatedAt());
                    return dto;
                }).toList();
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("content", content);
        body.put("totalElements", result.getTotalElements());
        body.put("page", result.getNumber());
        body.put("size", result.getSize());
        return ResponseEntity.ok(body);
    }

    // Proof document attached to a reviewer application (Admin only).
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/users/{id}/reviewer-proof")
    public ResponseEntity<byte[]> reviewerProof(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null || user.getReviewerProofFileData() == null
                || user.getReviewerProofFileData().length == 0) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        String type = user.getReviewerProofFileType() != null
                ? user.getReviewerProofFileType() : "application/octet-stream";
        String fileName = user.getReviewerProofFileName() != null
                ? user.getReviewerProofFileName().replace("\"", "") : "proof-document";
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, type)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + fileName + "\"")
                .body(user.getReviewerProofFileData());
    }

    private static Map<String, Object> toMap(User u) {
        // LinkedHashMap: several reviewer fields are nullable and Map.of
        // rejects null values.
        Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("id", u.getId());
        map.put("fullName", u.getFullName());
        map.put("username", u.getUsername());
        map.put("email", u.getEmail());
        map.put("role", u.getRole().name());
        map.put("reviewerRequestStatus", UserController.normalize(u.getReviewerRequestStatus()));
        map.put("reviewerExpertise", u.getReviewerExpertise());
        map.put("reviewerMotivation", u.getReviewerMotivation());
        map.put("reviewerExperience", u.getReviewerExperience());
        map.put("reviewerAppliedAt", u.getReviewerAppliedAt());
        map.put("reviewerProofFileName", u.getReviewerProofFileName());
        return map;
    }
}

