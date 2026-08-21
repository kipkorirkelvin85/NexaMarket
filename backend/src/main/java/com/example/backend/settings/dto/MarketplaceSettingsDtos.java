package com.example.backend.settings.dto;

import com.example.backend.settings.ReferralAttributionModel;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class MarketplaceSettingsDtos {
    private MarketplaceSettingsDtos() {}

    public record MarketplaceSettingsResponse(
            BigDecimal minimumAgentPayout,
            int referralAttributionDays,
            ReferralAttributionModel referralAttributionModel,
            boolean orderingEnabled,
            boolean sellerRegistrationEnabled,
            boolean agentRegistrationEnabled,
            boolean productSubmissionsEnabled,
            boolean maintenanceMode,
            String supportEmail,
            String supportPhone,
            String buyerSupportMessage,
            Instant updatedAt
    ) {}

    public record PublicMarketplaceSettingsResponse(
            BigDecimal minimumAgentPayout,
            int referralAttributionDays,
            ReferralAttributionModel referralAttributionModel,
            boolean orderingEnabled,
            boolean sellerRegistrationEnabled,
            boolean agentRegistrationEnabled,
            boolean productSubmissionsEnabled,
            boolean maintenanceMode,
            String supportEmail,
            String supportPhone,
            String buyerSupportMessage
    ) {}

    public record UpdateMarketplaceSettingsRequest(
            @NotNull @DecimalMin(value = "0.00") @Digits(integer = 17, fraction = 2) BigDecimal minimumAgentPayout,
            @Min(1) @Max(365) int referralAttributionDays,
            @NotNull ReferralAttributionModel referralAttributionModel,
            boolean orderingEnabled,
            boolean sellerRegistrationEnabled,
            boolean agentRegistrationEnabled,
            boolean productSubmissionsEnabled,
            boolean maintenanceMode,
            @Email @Size(max = 255) String supportEmail,
            @Pattern(regexp = "^$|^\\+?[0-9 ()-]{7,30}$", message = "must be a valid support phone number") @Size(max = 50) String supportPhone,
            @Size(max = 1000) String buyerSupportMessage
    ) {}
}
