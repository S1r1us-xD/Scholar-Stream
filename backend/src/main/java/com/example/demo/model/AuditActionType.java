package com.example.demo.model;

// Immutable audit trail action types (Phase 3B). Written server-side as a
// byproduct of existing business actions; entries are never updated/deleted.
public enum AuditActionType {
    USER_REGISTERED,
    USER_ROLE_CHANGED,
    PAPER_SUBMITTED,
    PAPER_REVISED,
    PAPER_APPROVED,
    PAPER_REJECTED,
    PAPER_DELETED,
    REVIEW_SUBMITTED,
    REVIEWER_APPLICATION_SUBMITTED,
    REVIEWER_APPLICATION_APPROVED,
    REVIEWER_APPLICATION_REJECTED,
    REVIEWER_ASSIGNED
}