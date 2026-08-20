package com.example.backend.settings;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.settings.dto.MarketplaceSettingsDtos.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class MarketplaceSettingsController {
    private final MarketplaceSettingsService service;
    private final AdminAuditService audit;

    public MarketplaceSettingsController(MarketplaceSettingsService service, AdminAuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping("/api/v1/marketplace/settings")
    public PublicMarketplaceSettingsResponse publicSettings() { return service.publicSettings(); }

    @GetMapping("/api/v1/admin/settings/marketplace")
    @PreAuthorize("hasRole('ADMIN')")
    public MarketplaceSettingsResponse adminSettings() { return service.get(); }

    @PutMapping("/api/v1/admin/settings/marketplace")
    @PreAuthorize("hasRole('ADMIN')")
    public MarketplaceSettingsResponse update(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http,
            @Valid @RequestBody UpdateMarketplaceSettingsRequest request
    ) {
        MarketplaceSettingsResponse before = service.get();
        MarketplaceSettingsResponse after = service.update(request);
        audit.record(jwt, http, "MARKETPLACE_SETTINGS_UPDATE", "MARKETPLACE_SETTINGS", 1, before, after, null);
        return after;
    }
}
