package com.example.backend.auth;

public class RegistrationRoleNotAllowedException extends RuntimeException {
    public RegistrationRoleNotAllowedException(String message) {
        super(message);
    }
}
