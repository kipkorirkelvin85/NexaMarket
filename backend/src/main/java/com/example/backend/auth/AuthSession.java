package com.example.backend.auth;

import com.example.backend.auth.dto.AuthResponse;

record AuthSession(AuthResponse response, String refreshToken) {
}
