package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// A bookmark links one user to one paper. The username is always set on the
// server from the JWT — the client can never bookmark on behalf of someone
// else. paperId is kept as a plain column (no FK) so papers can be deleted
// without cascading constraint errors.
@Entity
@Table(name = "bookmarks")
public class Bookmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Owner of the bookmark (username, from the JWT)
    @Column
    private String username;

    // The bookmarked paper
    @Column(name = "paper_id")
    private Long paperId;

    @Column
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Long getPaperId() {
        return paperId;
    }

    public void setPaperId(Long paperId) {
        this.paperId = paperId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


