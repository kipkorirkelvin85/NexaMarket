package com.example.backend.account;

import com.example.backend.account.dto.ChangePasswordRequest;
import com.example.backend.account.dto.UpdateAccountRequest;
import com.example.backend.auth.dto.MessageResponse;
import com.example.backend.auth.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/account")
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) { this.service = service; }

    @PatchMapping
    public UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateAccount(Long.valueOf(jwt.getSubject()), request);
    }

    @PostMapping("/password")
    public MessageResponse password(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        service.changePassword(Long.valueOf(jwt.getSubject()), request);
        return new MessageResponse("Password changed successfully.");
    }
}
