package com.example.demo.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ERole role = ERole.ROLE_USER;

    // Reviewer application lifecycle: NONE, PENDING, APPROVED, REJECTED.
    // NULL (existing rows) is treated as NONE.
    @Column
    private String reviewerRequestStatus;

    // ---- Reviewer application details (professional evaluation package) ----
    // Why the applicant needs reviewer access (mandatory to apply).
    @Lob
    @Column(columnDefinition = "TEXT")
    private String reviewerMotivation;

    // Experience & qualifications summary (mandatory to apply).
    @Lob
    @Column(columnDefinition = "TEXT")
    private String reviewerExperience;

    // Fields of expertise (e.g. Machine Learning, NLP).
    @Column
    private String reviewerExpertise;

    // ISO timestamp of when the application was submitted.
    @Column
    private String reviewerAppliedAt;

    // Optional proof document (CV, certificates, publications) — Admin-only.
    @Column
    private String reviewerProofFileName;

    @Column
    private String reviewerProofFileType;

    @Lob
    @com.fasterxml.jackson.annotation.JsonIgnore
    // Explicit LONGBLOB: Hibernate's default mapping for @Lob byte[] on MySQL
    // is TINYBLOB (255 bytes), which breaks every real document upload.
    @Column(name = "reviewer_proof_file_data", columnDefinition = "LONGBLOB")
    private byte[] reviewerProofFileData;


    // ID
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }


    // Full Name
    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }


    // Email
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }


    // Username
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }


    // Password
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }


    // Role
    public ERole getRole() {
        return role;
    }

    public void setRole(ERole role) {
        this.role = role;
    }

    // Reviewer application status
    public String getReviewerRequestStatus() {
        return reviewerRequestStatus;
    }

    public void setReviewerRequestStatus(String reviewerRequestStatus) {
        this.reviewerRequestStatus = reviewerRequestStatus;
    }

    // Public "about" text shown on the owner's public profile (Phase 3D).
    @Lob
    @Column(columnDefinition = "TEXT")
    private String bio;

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    // Reviewer application details
    public String getReviewerMotivation() {
        return reviewerMotivation;
    }

    public void setReviewerMotivation(String reviewerMotivation) {
        this.reviewerMotivation = reviewerMotivation;
    }

    public String getReviewerExperience() {
        return reviewerExperience;
    }

    public void setReviewerExperience(String reviewerExperience) {
        this.reviewerExperience = reviewerExperience;
    }

    public String getReviewerExpertise() {
        return reviewerExpertise;
    }

    public void setReviewerExpertise(String reviewerExpertise) {
        this.reviewerExpertise = reviewerExpertise;
    }

    public String getReviewerAppliedAt() {
        return reviewerAppliedAt;
    }

    public void setReviewerAppliedAt(String reviewerAppliedAt) {
        this.reviewerAppliedAt = reviewerAppliedAt;
    }

    public String getReviewerProofFileName() {
        return reviewerProofFileName;
    }

    public void setReviewerProofFileName(String reviewerProofFileName) {
        this.reviewerProofFileName = reviewerProofFileName;
    }

    public String getReviewerProofFileType() {
        return reviewerProofFileType;
    }

    public void setReviewerProofFileType(String reviewerProofFileType) {
        this.reviewerProofFileType = reviewerProofFileType;
    }

    public byte[] getReviewerProofFileData() {
        return reviewerProofFileData;
    }

    public void setReviewerProofFileData(byte[] reviewerProofFileData) {
        this.reviewerProofFileData = reviewerProofFileData;
    }
}