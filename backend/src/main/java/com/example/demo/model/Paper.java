package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "papers")
public class Paper {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    // Review lifecycle: PENDING → APPROVED | REJECTED (see PaperStatus).
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaperStatus status = PaperStatus.PENDING;

    @Column(nullable = false)
    private Integer pages;

    @ManyToOne
    @JoinColumn(nullable = true)
    private Category category;

    // Uploader's username (set automatically from the JWT at upload time).
    @Column
    private String author;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String abstractText;

    // Reviewer outcome (set by the review flow): who reviewed it and what
    // they said. Status itself already carries APPROVED / REJECTED.
    @Column
    private String reviewedBy;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String reviewRemark;

    // Revision counter — 1 on first upload, +1 per resubmission (see /revise).
    @Column
    private Integer version;

    // Optional comma-separated keywords powering paper search.
    @Column(length = 255)
    private String keywords;

    // ISO timestamp of the upload / latest revision.
    @Column
    private String uploadedAt;

    // Attached document, stored in the database and served for viewing via
    // GET /api/papers/{id}/file. The raw bytes are excluded from JSON so
    // list responses stay small.
    @Column
    private String fileName;

    @Column
    private String fileType;

    @Lob
    @JsonIgnore
    // Explicit LONGBLOB: Hibernate's default mapping for @Lob byte[] on MySQL
    // is TINYBLOB (255 bytes), which breaks every real document upload.
    @Column(name = "file_data", columnDefinition = "LONGBLOB")
    private byte[] fileData;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public PaperStatus getStatus() {
        return status;
    }

    public void setStatus(PaperStatus status) {
        this.status = status;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    // Author (uploader username)
    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    // Abstract
    public String getAbstractText() {
        return abstractText;
    }

    public void setAbstractText(String abstractText) {
        this.abstractText = abstractText;
    }

    // Reviewer outcome
    public String getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(String reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public String getReviewRemark() {
        return reviewRemark;
    }

    public void setReviewRemark(String reviewRemark) {
        this.reviewRemark = reviewRemark;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public String getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(String uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    // Attached document
    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public byte[] getFileData() {
        return fileData;
    }

    public void setFileData(byte[] fileData) {
        this.fileData = fileData;
    }
}


