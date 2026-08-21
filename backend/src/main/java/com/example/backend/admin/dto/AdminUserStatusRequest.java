package com.example.backend.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminUserStatusRequest(
        @NotBlank
        @Size(max = 500)
        String reason
) {
}
