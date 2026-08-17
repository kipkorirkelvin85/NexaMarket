package com.example.backend.auth.dto;

import com.example.backend.role.RoleName;
import com.example.backend.user.User;
import com.example.backend.user.UserStatus;

import java.util.Set;
import java.util.TreeSet;

public record UserResponse(
        Long id,
        String email,
        String phoneNumber,
        String firstName,
        String lastName,
        UserStatus status,
        boolean emailVerified,
        boolean phoneVerified,
        Set<RoleName> roles
) {
    public static UserResponse from(User user) {
        Set<RoleName> roles = new TreeSet<>();
        user.getRoles().forEach(role -> roles.add(role.getName()));
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getFirstName(),
                user.getLastName(),
                user.getStatus(),
                user.isEmailVerified(),
                user.isPhoneVerified(),
                roles
        );
    }
}
