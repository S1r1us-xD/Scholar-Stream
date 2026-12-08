package com.example.demo.model;

// Review lifecycle of a paper. PENDING = private (author/reviewers/admins),
// APPROVED = public, REJECTED = private (author + reviewing reviewer + admins).
public enum PaperStatus {
    PENDING,
    APPROVED,
    REJECTED
}