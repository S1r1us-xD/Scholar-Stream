package com.example.demo.controller;

import com.example.demo.repository.CategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
@CrossOrigin(origins = "*", maxAge = 3600)
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // Full catalog for the searchable category picker — the frontend groups
    // it by `domain`. Seeded by DataInitializer from CategoryCatalog, so this
    // endpoint is the single source of truth for available categories.
    @PreAuthorize("hasAnyAuthority('ROLE_AUTHOR', 'ROLE_USER', 'ROLE_ADMIN', 'ROLE_REVIEWER')")
    @GetMapping
    public ResponseEntity<?> all() {
        return ResponseEntity.ok(categoryRepository.findAllByOrderByIdAsc());
    }
}