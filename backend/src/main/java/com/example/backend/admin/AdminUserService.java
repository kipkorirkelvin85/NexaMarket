package com.example.backend.admin;

import com.example.backend.admin.dto.AdminUserResponse;
import com.example.backend.role.Role;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class AdminUserService {
    private final UserRepository users;

    public AdminUserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listUsers() {
        return users.findAllWithRoles().stream().map(this::toResponse).toList();
    }

    private AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getFirstName(),
                user.getLastName(),
                user.getStatus(),
                user.isEmailVerified(),
                user.isPhoneVerified(),
                user.getRoles().stream().map(Role::getName).sorted(Comparator.comparing(Enum::name)).toList(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
