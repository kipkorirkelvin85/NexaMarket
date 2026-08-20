package com.example.backend.account;

import com.example.backend.account.dto.ChangePasswordRequest;
import com.example.backend.account.dto.UpdateAccountRequest;
import com.example.backend.auth.dto.UserResponse;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AccountService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AccountService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse updateAccount(Long userId, UpdateAccountRequest request) {
        User user = requireUser(userId);
        String phone = normalizePhone(request.phoneNumber());
        if (phone != null && !phone.equals(user.getPhoneNumber()) && users.existsByPhoneNumber(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already exists with this phone number.");
        }
        boolean phoneChanged = user.getPhoneNumber() == null ? phone != null : !user.getPhoneNumber().equals(phone);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhoneNumber(phone);
        if (phoneChanged) user.setPhoneVerified(false);
        return UserResponse.from(users.saveAndFlush(user));
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must be different from the current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.saveAndFlush(user);
    }

    private User requireUser(Long id) {
        return users.findWithRolesById(id).orElseThrow(() -> new ResourceNotFoundException("User account could not be found."));
    }

    private static String normalizePhone(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
