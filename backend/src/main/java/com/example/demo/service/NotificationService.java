package com.example.demo.service;

import com.example.demo.model.ERole;
import com.example.demo.model.Notification;
import com.example.demo.model.NotificationType;
import com.example.demo.model.User;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Phase 2: notifications are created SERVER-SIDE as a byproduct of real
// business events (upload, review decision, reviewer application, ...).
// One notification per real event — never client-triggered.
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notify(User recipient, NotificationType type, String title, String message, Long relatedEntityId) {
        if (recipient == null) {
            return;
        }
        Notification n = new Notification();
        n.setRecipient(recipient);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRelatedEntityId(relatedEntityId);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now().toString());
        notificationRepository.save(n);
    }

    // Resolves a username (paper.author, applicant, ...) to its account.
    @Transactional
    public void notifyUsername(String username, NotificationType type, String title, String message, Long relatedEntityId) {
        if (username == null) {
            return;
        }
        userRepository.findByUsername(username).ifPresent(u -> notify(u, type, title, message, relatedEntityId));
    }

    // Broadcasts to every account holding a role (all Reviewers / all Admins).
    @Transactional
    public void notifyRole(ERole role, NotificationType type, String title, String message, Long relatedEntityId) {
        for (User u : userRepository.findByRole(role)) {
            notify(u, type, title, message, relatedEntityId);
        }
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllReadByRecipient(userId);
    }
}