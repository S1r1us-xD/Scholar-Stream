package com.example.demo.exception;

public class PaperConflictException extends RuntimeException {
    public PaperConflictException(String message) {
        super(message);
    }
}

