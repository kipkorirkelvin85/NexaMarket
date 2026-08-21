package com.example.backend.auth.security;

import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AccountStatusFilter extends OncePerRequestFilter {

    private final UserRepository users;

    public AccountStatusFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication instanceof JwtAuthenticationToken jwtAuthentication
                && authentication.isAuthenticated()) {

            Jwt jwt = jwtAuthentication.getToken();

            Long userId;
            try {
                userId = Long.valueOf(jwt.getSubject());
            } catch (RuntimeException ex) {
                reject(response, "The authenticated account is invalid.");
                return;
            }

            User user = users.findById(userId).orElse(null);

            if (user == null) {
                reject(response, "The authenticated account no longer exists.");
                return;
            }

            if (user.getStatus() == UserStatus.SUSPENDED) {
                reject(response, "This account has been suspended.");
                return;
            }

            if (user.getStatus() == UserStatus.DISABLED) {
                reject(response, "This account has been disabled.");
                return;
            }

            if (user.getStatus() != UserStatus.ACTIVE) {
                reject(response, "This account is not active.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void reject(
            HttpServletResponse response,
            String message
    ) throws IOException {
        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");

        String safeMessage = message
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");

        response.getWriter().write(
                "{\"code\":\"ACCOUNT_NOT_ACTIVE\",\"message\":\""
                        + safeMessage
                        + "\"}"
        );
    }
}
