package com.example.demo.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Self-healing schema repair for databases created by older builds.
 *
 * Hibernate mapped the paper document column to MySQL TINYBLOB (255 bytes),
 * which made every real document upload fail with "Data too long for column
 * 'file_data'". Because ddl-auto=update never alters existing column types,
 * this runner checks the live column type on startup and upgrades it to
 * LONGBLOB when needed.
 */
@Component
@Order(1) // run before the data seeders
public class SchemaRepair implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public SchemaRepair(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            String dataType = jdbcTemplate.query(
                "SELECT DATA_TYPE FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'papers' AND COLUMN_NAME = 'file_data'",
                rs -> rs.next() ? rs.getString(1) : null);
            if (dataType != null && !"longblob".equalsIgnoreCase(dataType)) {
                jdbcTemplate.execute("ALTER TABLE papers MODIFY COLUMN file_data LONGBLOB NULL");
                System.out.println("[SchemaRepair] papers.file_data upgraded from " + dataType + " to LONGBLOB");
            }

            // Reviewer proof documents live on the users table and share the
            // same LONGBLOB requirement (defensive repair for older builds).
            String proofDataType = jdbcTemplate.query(
                "SELECT DATA_TYPE FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'reviewer_proof_file_data'",
                rs -> rs.next() ? rs.getString(1) : null);
            if (proofDataType != null && !"longblob".equalsIgnoreCase(proofDataType)) {
                jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN reviewer_proof_file_data LONGBLOB NULL");
                System.out.println("[SchemaRepair] users.reviewer_proof_file_data upgraded from "
                        + proofDataType + " to LONGBLOB");
            }

            // The old reviews table has rating INT NOT NULL. Reviews now record
            // APPROVED/REJECTED decisions and no longer write a rating, so the
            // column must be nullable or every new review insert would fail.
            String ratingNullable = jdbcTemplate.query(
                "SELECT IS_NULLABLE FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'rating'",
                rs -> rs.next() ? rs.getString(1) : null);
            if ("NO".equalsIgnoreCase(ratingNullable)) {
                jdbcTemplate.execute("ALTER TABLE reviews MODIFY COLUMN rating INT NULL");
                System.out.println("[SchemaRepair] reviews.rating changed to nullable");
            }
        } catch (Exception e) {
            // Never block application startup because of a repair attempt.
            System.out.println("[SchemaRepair] skipped: " + e.getMessage());
        }
    }
}
