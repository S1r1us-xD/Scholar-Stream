package com.example.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/comments")
@CrossOrigin(origins = "*", maxAge = 3600)
public class CommentController {

    @GetMapping
    public ResponseEntity<Map<String, String>> list() {
        return ResponseEntity.ok(Map.of("message", "Comment endpoint"));
    }
}

