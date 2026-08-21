package com.example.backend.admin.dto;

import com.example.backend.role.RoleName;
import com.example.backend.user.UserStatus;
import com.example.backend.user.CommercialRestriction;

import java.time.Instant;
import java.util.List;

public record AdminUserResponse(
        Long id,
        String email,
        String phoneNumber,
        String firstName,
        String lastName,
        UserStatus status,
        CommercialRestriction commercialRestriction,
        boolean emailVerified,
        boolean phoneVerified,
        List<RoleName> roles,
        Instant createdAt,
        Instant updatedAt
) {
}
