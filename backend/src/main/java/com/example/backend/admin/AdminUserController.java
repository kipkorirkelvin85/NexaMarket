package com.example.backend.admin;

import com.example.backend.admin.dto.AdminUserResponse;
import com.example.backend.admin.dto.AdminUserStatusRequest;
import com.example.backend.audit.AdminAuditService;
import com.example.backend.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService users;
    private final AccountEnforcementService enforcement;
    private final AdminAuditService audit;

    public AdminUserController(
            AdminUserService users,
            AccountEnforcementService enforcement,
            AdminAuditService audit
    ) {
        this.users = users;
        this.enforcement = enforcement;
        this.audit = audit;
    }

    @GetMapping
    public List<AdminUserResponse> listUsers() {
        return users.listUsers();
    }

    @PatchMapping("/{userId}/suspend")
    public AdminUserResponse suspend(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http
    ) {
        preventSelfMutation(userId, jwt);

        AdminUserResponse before = users.getUser(userId);
        User changed = enforcement.suspend(userId, request.reason());
        AdminUserResponse after = users.toResponse(changed);

        audit.record(
                jwt,
                http,
                "USER_ACCOUNT_SUSPEND",
                "USER",
                userId,
                before,
                after,
                AdminAuditService.metadata(
                        "reason", request.reason()
                )
        );

        return after;
    }

    @PatchMapping("/{userId}/restrict")
    public AdminUserResponse restrict(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http
    ) {
        preventSelfMutation(userId, jwt);

        AdminUserResponse before = users.getUser(userId);
        User changed = enforcement.restrict(userId, request.reason());
        AdminUserResponse after = users.toResponse(changed);

        audit.record(
                jwt,
                http,
                "USER_ACCOUNT_RESTRICT",
                "USER",
                userId,
                before,
                after,
                AdminAuditService.metadata(
                        "reason", request.reason()
                )
        );

        return after;
    }

    @PatchMapping("/{userId}/unrestrict")
    public AdminUserResponse unrestrict(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http
    ) {
        preventSelfMutation(userId, jwt);

        AdminUserResponse before = users.getUser(userId);
        User changed = enforcement.liftRestriction(userId, request.reason());
        AdminUserResponse after = users.toResponse(changed);

        audit.record(
                jwt,
                http,
                "USER_ACCOUNT_UNRESTRICT",
                "USER",
                userId,
                before,
                after,
                AdminAuditService.metadata(
                        "reason", request.reason()
                )
        );

        return after;
    }

    @PatchMapping("/{userId}/restore")
    public AdminUserResponse restore(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http
    ) {
        preventSelfMutation(userId, jwt);

        AdminUserResponse before = users.getUser(userId);
        User changed = enforcement.restore(userId, request.reason());
        AdminUserResponse after = users.toResponse(changed);

        audit.record(
                jwt,
                http,
                "USER_ACCOUNT_RESTORE",
                "USER",
                userId,
                before,
                after,
                AdminAuditService.metadata(
                        "reason", request.reason()
                )
        );

        return after;
    }

    private void preventSelfMutation(Long userId, Jwt jwt) {
        Long adminUserId = Long.valueOf(jwt.getSubject());

        if (adminUserId.equals(userId)) {
            throw new IllegalStateException(
                    "Administrators cannot suspend or restore their own account."
            );
        }
    }
}
