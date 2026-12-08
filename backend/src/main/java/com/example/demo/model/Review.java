package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Legacy column from the old schema. Kept mapped (nullable) so Hibernate
    // inserts don't violate the existing NOT NULL constraint; new reviews
    // don't use a numeric rating, they record APPROVED / REJECTED decisions.
    @Column
    private Integer rating;

    // The paper this review belongs to.
    @Column(name = "paper_id")
    private Long paperId;

    // Reviewer username (set from the JWT on the server).
    @Column
    private String reviewer;

    // APPROVED or REJECTED
    @Column(length = 16)
    private String decision;

    // The reviewer's written remark shown to the author on the papers pages.
    @Lob
    @Column(columnDefinition = "TEXT")
    private String remark;

    @Column
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public Long getPaperId() {
        return paperId;
    }

    public void setPaperId(Long paperId) {
        this.paperId = paperId;
    }

    public String getReviewer() {
        return reviewer;
    }

    public void setReviewer(String reviewer) {
        this.reviewer = reviewer;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


