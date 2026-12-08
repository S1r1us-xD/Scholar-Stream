package com.example.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Pattern(
        regexp = "^[A-Za-z .]+$",
        message = "Full name can contain only letters, spaces and dots"
    )
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email address")
    private String email;

    @NotBlank(message = "Username is required")
    @Pattern(
        regexp = "^[A-Za-z0-9_]{3,20}$",
        message = "Username must be 3-20 characters: letters, numbers or underscore"
    )
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    // Optional self-selected role: "USER" (default) or "AUTHOR".
    // Reviewer and Admin can never be chosen at registration time.
    private String role;

    // Reviewer application details (only meaningful when applyReviewer=true).
    private Boolean applyReviewer;
    private String reviewerMotivation;
    private String reviewerExperience;
    private String reviewerExpertise;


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


    // Role (optional)
    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }


    // Reviewer application details
    public Boolean getApplyReviewer() {
        return applyReviewer;
    }

    public void setApplyReviewer(Boolean applyReviewer) {
        this.applyReviewer = applyReviewer;
    }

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
}