package com.example.backend.auth;

import com.example.backend.auth.dto.AuthResponse;
import com.example.backend.auth.dto.LoginRequest;
import com.example.backend.auth.dto.RegisterRequest;
import com.example.backend.auth.dto.UserResponse;
import com.example.backend.auth.security.JwtService;
import com.example.backend.auth.token.RefreshToken;
import com.example.backend.auth.token.RefreshTokenService;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.role.Role;
import com.example.backend.role.RoleName;
import com.example.backend.role.RoleRepository;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import com.example.backend.settings.MarketplaceSettingsService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final MarketplaceSettingsService marketplaceSettings;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            MarketplaceSettingsService marketplaceSettings
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.marketplaceSettings = marketplaceSettings;
    }

    @Transactional
    public AuthSession register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phoneNumber());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new AuthConflictException("An account already exists with this email address.");
        }
        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw new AuthConflictException("An account already exists with this phone number.");
        }

        RoleName requestedRole = request.role() == null ? RoleName.BUYER : request.role();
        if (requestedRole == RoleName.ADMIN) {
            throw new RegistrationRoleNotAllowedException("ADMIN accounts cannot be created through public registration.");
        }

        marketplaceSettings.requireRegistrationAllowed(requestedRole.name());

        Role role = roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new IllegalStateException("Required role is missing: " + requestedRole));

        User user = new User();
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setStatus(UserStatus.ACTIVE);
        user.getRoles().add(role);

        user = userRepository.save(user);
        return issueSession(user);
    }

    @Transactional
    public AuthSession login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findWithRolesByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account could not be found."));
        return issueSession(user);
    }

    @Transactional
    public AuthSession refresh(String rawRefreshToken) {
        RefreshToken current = refreshTokenService.requireActive(rawRefreshToken);
        User user = userRepository.findWithRolesById(current.getUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account could not be found."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            refreshTokenService.revoke(current);
            throw new InvalidRefreshTokenException("This account is not currently active.");
        }

        refreshTokenService.revoke(current);
        return issueSession(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeRawTokenIfPresent(rawRefreshToken);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(Long userId) {
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account could not be found."));
        return UserResponse.from(user);
    }

    private AuthSession issueSession(User user) {
        JwtService.IssuedAccessToken accessToken = jwtService.issueAccessToken(user);
        RefreshTokenService.IssuedRefreshToken refreshToken = refreshTokenService.issue(user);
        AuthResponse response = AuthResponse.bearer(
                accessToken.token(),
                accessToken.expiresInSeconds(),
                UserResponse.from(user)
        );
        return new AuthSession(response, refreshToken.rawToken());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}
