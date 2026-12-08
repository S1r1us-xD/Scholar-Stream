package com.example.demo.config;

import com.example.demo.model.Category;
import com.example.demo.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    public DataInitializer(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        seedCategories();
    }

    // Seeds the full category catalog (single source of truth:
    // CategoryCatalog). Idempotent: existing names are never duplicated, and
    // names that appear under multiple domains in the source list are created
    // exactly once (first occurrence wins).
    private void seedCategories() {
        // Legacy default FK target — kept for papers created before the
        // category picker existed.
        if (categoryRepository.findByName("General").isEmpty()) {
            Category general = new Category();
            general.setName("General");
            general.setDomain("General");
            categoryRepository.save(general);
        }

        Set<String> seen = new HashSet<>();
        seen.add("General");
        CategoryCatalog.catalog().forEach((domain, names) -> {
            for (String name : names) {
                if (!seen.add(name)) {
                    continue; // duplicated across domains in the source list
                }
                if (categoryRepository.findByName(name).isPresent()) {
                    continue; // already in the database
                }
                Category c = new Category();
                c.setName(name);
                c.setDomain(domain);
                categoryRepository.save(c);
            }
        });

        // Backfill the domain on legacy rows that predate the column.
        for (Category c : categoryRepository.findAll()) {
            if (c.getDomain() == null || c.getDomain().isBlank()) {
                c.setDomain("General");
                categoryRepository.save(c);
            }
        }
    }
}