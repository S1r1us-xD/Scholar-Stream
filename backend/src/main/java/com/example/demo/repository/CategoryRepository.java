package com.example.demo.repository;

import com.example.demo.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Used by the seeder to guarantee a category is never created twice.
    java.util.Optional<Category> findByName(String name);

    // Seed order (domain by domain) is preserved for the UI group order.
    java.util.List<Category> findAllByOrderByIdAsc();
}

