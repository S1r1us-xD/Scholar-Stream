package com.example.demo.service;

import com.example.demo.model.AuditActionType;
import com.example.demo.model.AuditLog;
import com.example.demo.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

// Phase 3B: audit entries are written server-side as a byproduct of the
// existing service/controller actions. Non-sensitive metadata only — never
// passwords, tokens, or document contents. Entries are immutable.
@Service
public class AuditService {

    @Autowired(required = false)
    private AuditLogRepository auditLogRepository;

    public AuditService() {
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setAuditLogRepository(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    // Null-safe: callers can invoke this unconditionally after any action.
    public void record(AuditActionType actionType, String performedBy, String targetType,
                       Long targetEntityId, String description) {
        if (auditLogRepository == null) {
            return;
        }
        AuditLog entry = new AuditLog();
        entry.setActionType(actionType);
        entry.setPerformedBy(performedBy);
        entry.setTargetType(targetType);
        entry.setTargetEntityId(targetEntityId);
        entry.setDescription(description);
        entry.setCreatedAt(LocalDateTime.now().toString());
        auditLogRepository.save(entry);
    }
}