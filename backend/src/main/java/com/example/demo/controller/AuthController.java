package com.example.demo.controller;

import com.example.demo.dto.JwtResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.MessageResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.model.ERole;
import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.security.jwt.JwtUtils;
import com.example.demo.security.services.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*", maxAge = 3600)
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    // Phase 3B: USER_REGISTERED audit entries.
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.demo.service.AuditService auditService;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
    }

    // JSON registration (API clients; no proof-document support).
    @PostMapping(value = "/register", consumes = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> registerJson(@Valid @RequestBody RegisterRequest request) {
        return createUser(
                request.getFullName(),
                request.getEmail(),
                request.getUsername(),
                request.getPassword(),
                request.getRole(),
                Boolean.TRUE.equals(request.getApplyReviewer()),
                request.getReviewerMotivation(),
                request.getReviewerExperience(),
                request.getReviewerExpertise(),
                null);
    }

    // Multipart registration: the same fields plus the reviewer application
    // details and an optional proof document (CV, certificates, publications)
    // stored in the database for Admin evaluation only.
    @PostMapping(value = "/register", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> registerForm(
            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "applyReviewer", required = false) String applyReviewer,
            @RequestParam(value = "reviewerMotivation", required = false) String reviewerMotivation,
            @RequestParam(value = "reviewerExperience", required = false) String reviewerExperience,
            @RequestParam(value = "reviewerExpertise", required = false) String reviewerExpertise,
            @RequestParam(value = "proofFile", required = false) org.springframework.web.multipart.MultipartFile proofFile) {
        boolean wantsReviewer = "true".equalsIgnoreCase(applyReviewer) || "on".equalsIgnoreCase(applyReviewer);
        return createUser(fullName, email, username, password, role, wantsReviewer,
                reviewerMotivation, reviewerExperience, reviewerExpertise, proofFile);
    }

    private ResponseEntity<?> createUser(
            String fullName,
            String email,
            String username,
            String password,
            String role,
            boolean applyReviewer,
            String motivation,
            String experience,
            String expertise,
            org.springframework.web.multipart.MultipartFile proofFile) {

        // Check if email already exists
        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new MessageResponse("Email already in use"));
        }

        // Check if username already exists
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new MessageResponse("Username already in use"));
        }

        // Reviewer applications are evaluated by an Admin, so they must be
        // substantive: motivation AND experience are mandatory (min 30 chars).
        if (applyReviewer
                && (motivation == null || motivation.trim().length() < 30
                    || experience == null || experience.trim().length() < 30)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(
                            "A reviewer application needs your motivation and your experience "
                                    + "(at least 30 characters each)."));
        }

        // Optional proof document: stored for Admin evaluation only. Cap: 5 MB.
        byte[] proofData = null;
        String proofName = null;
        String proofType = null;
        if (applyReviewer && proofFile != null && !proofFile.isEmpty()) {
            if (proofFile.getSize() > 5L * 1024 * 1024) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new MessageResponse("Proof document is too large. Maximum size is 5 MB."));
            }
            try {
                proofData = proofFile.getBytes();
                proofName = proofFile.getOriginalFilename();
                proofType = proofFile.getContentType();
            } catch (java.io.IOException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new MessageResponse("Could not read the proof document. Please try again."));
            }
        }

        // Optional role selection: the registrant may pick AUTHOR (can upload
        // and manage their own papers) or USER (read-only). No selection
        // defaults to ROLE_USER. Reviewer is granted only via the admin
        // approval flow, and Admin can never be self-assigned at registration.
        ERole selectedRole = ERole.ROLE_USER;
        String requestedRole = role;
        if (requestedRole != null && !requestedRole.trim().isEmpty()) {
            String normalized = requestedRole.trim().toUpperCase().replace(' ', '_');
            if (!normalized.startsWith("ROLE_")) {
                normalized = "ROLE_" + normalized;
            }
            if ("ROLE_AUTHOR".equals(normalized)) {
                selectedRole = ERole.ROLE_AUTHOR;
            } else if (!"ROLE_USER".equals(normalized)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(new MessageResponse("Invalid role selection. Choose User or Author."));
            }
        }

        // Create new user
        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);
        user.setUsername(username);

        // Never store the raw password
        user.setPassword(passwordEncoder.encode(password));

        user.setRole(selectedRole);

        if (applyReviewer) {
            user.setReviewerRequestStatus("PENDING");
            user.setReviewerMotivation(motivation.trim());
            user.setReviewerExperience(experience.trim());
            user.setReviewerExpertise(expertise != null && !expertise.trim().isEmpty() ? expertise.trim() : null);
            user.setReviewerAppliedAt(java.time.LocalDateTime.now().toString());
            if (proofData != null) {
                user.setReviewerProofFileData(proofData);
                user.setReviewerProofFileName(proofName);
                user.setReviewerProofFileType(proofType);
            }
        }

        // Save user to database
        userRepository.save(user);

        if (auditService != null) {
            auditService.record(com.example.demo.model.AuditActionType.USER_REGISTERED,
                    user.getUsername(), "USER", user.getId(),
                    "Account registered as " + selectedRole.name());
        }

        return ResponseEntity.ok(
                new MessageResponse("Registered successfully")
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        UserDetailsImpl userDetails =
                (UserDetailsImpl) authentication.getPrincipal();

        String token = jwtUtils.generateToken(userDetails);

        // Return the account's REAL role and username so the frontend never
        // has to guess (this is what made the admin show up as ROLE_USER).
        return ResponseEntity.ok(new JwtResponse(
                token,
                userDetails.getUser().getRole().name(),
                userDetails.getUser().getUsername()
        ));
    }
}