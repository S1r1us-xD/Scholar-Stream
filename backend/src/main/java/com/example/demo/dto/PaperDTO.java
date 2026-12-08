package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public class PaperDTO {
    private Long id;

    // Title is mandatory on create — enforced with @Valid on the JSON
    // endpoint and re-checked in the service itself.
    @NotBlank(message = "Title is required")
    private String title;

    private Integer pages;
    private Long categoryId;

    public PaperDTO() {}

    public PaperDTO(Long id, String title) {
        this.id = id;
        this.title = title;
    }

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

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }
}

