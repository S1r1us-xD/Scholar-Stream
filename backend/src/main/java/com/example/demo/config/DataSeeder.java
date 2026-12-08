package com.example.demo.config;

import com.example.demo.model.ERole;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private static final String ADMIN_EMAIL = "admin@gmail.com";

    @Override
    public void run(String... args) {
        // Seed the one and only administrator account
        User admin = userRepository.findByEmail(ADMIN_EMAIL).orElse(null);

        if (admin == null) {
            admin = new User();
            admin.setFullName("Administrator");
            admin.setEmail(ADMIN_EMAIL);
            admin.setUsername("ADMIN");
            admin.setPassword(passwordEncoder.encode("Admin@123"));
            admin.setRole(ERole.ROLE_ADMIN);
            admin.setReviewerRequestStatus("NONE");
            userRepository.save(admin);
            return;
        }

        // Self-heal an admin row created by an older seed: the account must
        // ALWAYS hold ROLE_ADMIN and must never carry a stale reviewer
        // application (this is what made the admin show up as "ROLE_USER"
        // with an "Application PENDING" tag).
        boolean changed = false;
        if (admin.getRole() != ERole.ROLE_ADMIN) {
            admin.setRole(ERole.ROLE_ADMIN);
            changed = true;
        }
        if (!"NONE".equals(admin.getReviewerRequestStatus())) {
            admin.setReviewerRequestStatus("NONE");
            changed = true;
        }
        if (changed) {
            userRepository.save(admin);
        }
    }
}