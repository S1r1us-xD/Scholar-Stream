package com.example.demo.controller;

import com.example.demo.model.Notification;
import com.example.demo.model.User;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.services.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

// Phase 2: notification endpoints. The recipient is ALWAYS the
// authenticated principal from the JWT — a user can only ever read/modify
// their own notifications (403 otherwise).
@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*", maxAge = 3600)
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Autowired
    public NotificationController(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    private User currentUser(UserDetailsImpl me) {
        return userRepository.findByEmail(me.getUsername()).orElse(null);
    }

    // Stable JSON shape — the raw entity is never serialized (it would drag
    // the whole recipient User along).
    private Map<String, Object> toDto(Notification n) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", n.getId());
        dto.put("title", n.getTitle());
        dto.put("message", n.getMessage());
        dto.put("type", n.getType().name());
        dto.put("relatedEntityId", n.getRelatedEntityId());
        dto.put("read", n.isRead());
        dto.put("createdAt", n.getCreatedAt());
        return dto;
    }

    // GET /api/notifications?page=0&size=10 — newest first, paginated.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping
    public ResponseEntity<?> list(
            @AuthenticationPrincipal UserDetailsImpl me,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        User user = currentUser(me);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        Page<Notification> result = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
                user.getId(), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", result.getContent().stream().map(this::toDto).toList());
        body.put("totalElements", result.getTotalElements());
        body.put("page", result.getNumber());
        body.put("size", result.getSize());
        return ResponseEntity.ok(body);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping("/unread-count")
    public ResponseEntity<?> unreadCount(@AuthenticationPrincipal UserDetailsImpl me) {
        User user = currentUser(me);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        return ResponseEntity.ok(Map.of(
                "count", notificationRepository.countByRecipientIdAndIsReadFalse(user.getId())));
    }

    // PUT /api/notifications/{id}/read — ownership enforced (403 otherwise).
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @PutMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        User user = currentUser(me);
        Notification n = notificationRepository.findById(id).orElse(null);
        if (user == null || n == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Notification not found"));
        }
        if (!n.getRecipient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only access your own notifications");
        }
        n.setRead(true);
        notificationRepository.save(n);
        return ResponseEntity.ok(toDto(n));
    }

    // PUT /api/notifications/read-all — bulk read-marking, owner-scoped.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @PutMapping("/read-all")
    @Transactional
    public ResponseEntity<?> markAllRead(@AuthenticationPrincipal UserDetailsImpl me) {
        User user = currentUser(me);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
        }
        int updated = notificationRepository.markAllReadByRecipient(user.getId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read", "updated", updated));
    }

    // DELETE /api/notifications/{id} — ownership enforced (403 otherwise).
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, @AuthenticationPrincipal UserDetailsImpl me) {
        User user = currentUser(me);
        Notification n = notificationRepository.findById(id).orElse(null);
        if (user == null || n == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Notification not found"));
        }
        if (!n.getRecipient().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only access your own notifications");
        }
        notificationRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Notification deleted"));
    }
}