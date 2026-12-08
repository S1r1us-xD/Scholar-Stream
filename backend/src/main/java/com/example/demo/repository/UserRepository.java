package com.example.demo.repository;

import com.example.demo.model.ERole;
import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    // Broadcasts (e.g. reviewer queue updates, admin alerts on applications).
    java.util.List<User> findByRole(ERole role);
}