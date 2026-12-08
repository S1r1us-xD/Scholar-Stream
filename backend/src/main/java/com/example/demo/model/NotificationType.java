package com.example.demo.model;

// Structured notification types — one per real platform event. The same
// approve/reject types are reused for first submissions AND later revisions
// (a revision is just another pass through the same statuses).
public enum NotificationType {
    PAPER_SUBMITTED,
    PAPER_UNDER_REVIEW,
    PAPER_APPROVED,
    PAPER_REJECTED,
    PAPER_REVISION_REQUESTED,
    PAPER_RESUBMITTED,
    REVIEWER_ASSIGNED,
    REVIEWER_QUEUE_UPDATED,
    REVIEWER_APPLICATION_SUBMITTED,
    REVIEWER_APPLICATION_DECISION,
    PLATFORM_ANNOUNCEMENT
}