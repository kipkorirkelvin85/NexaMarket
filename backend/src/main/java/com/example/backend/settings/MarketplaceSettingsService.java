package com.example.backend.settings;

import com.example.backend.settings.dto.MarketplaceSettingsDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class MarketplaceSettingsService {
    private static final long SETTINGS_ID = 1L;
    private final MarketplaceSettingsRepository repository;

    public MarketplaceSettingsService(MarketplaceSettingsRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public MarketplaceSettingsResponse get() { return response(require()); }

    @Transactional(readOnly = true)
    public PublicMarketplaceSettingsResponse publicSettings() {
        MarketplaceSettings s = require();
        return new PublicMarketplaceSettingsResponse(
                s.getMinimumAgentPayout(), s.getReferralAttributionDays(), s.getReferralAttributionModel(),
                s.isOrderingEnabled(), s.isSellerRegistrationEnabled(),
                s.isAgentRegistrationEnabled(), s.isProductSubmissionsEnabled(), s.isMaintenanceMode(),
                s.getSupportEmail(), s.getSupportPhone(), s.getBuyerSupportMessage()
        );
    }

    @Transactional
    public MarketplaceSettingsResponse update(UpdateMarketplaceSettingsRequest request) {
        MarketplaceSettings s = require();
        s.setMinimumAgentPayout(request.minimumAgentPayout());
        s.setReferralAttributionDays(request.referralAttributionDays());
        s.setReferralAttributionModel(request.referralAttributionModel());
        s.setOrderingEnabled(request.orderingEnabled());
        s.setSellerRegistrationEnabled(request.sellerRegistrationEnabled());
        s.setAgentRegistrationEnabled(request.agentRegistrationEnabled());
        s.setProductSubmissionsEnabled(request.productSubmissionsEnabled());
        s.setMaintenanceMode(request.maintenanceMode());
        s.setSupportEmail(clean(request.supportEmail()));
        s.setSupportPhone(clean(request.supportPhone()));
        s.setBuyerSupportMessage(clean(request.buyerSupportMessage()));
        return response(repository.save(s));
    }

    @Transactional(readOnly = true)
    public BigDecimal minimumAgentPayout() { return require().getMinimumAgentPayout(); }

    @Transactional(readOnly = true)
    public int referralAttributionDays() {
        return require().getReferralAttributionDays();
    }

    @Transactional(readOnly = true)
    public ReferralAttributionModel referralAttributionModel() {
        return require().getReferralAttributionModel();
    }

    @Transactional(readOnly = true)
    public void requireOrderingAllowed() {
        MarketplaceSettings s = require();
        if (s.isMaintenanceMode()) throw new IllegalStateException("NexaMarket is temporarily in maintenance mode. New orders are unavailable.");
        if (!s.isOrderingEnabled()) throw new IllegalStateException("Marketplace ordering is temporarily unavailable.");
    }

    @Transactional(readOnly = true)
    public void requireProductSubmissionAllowed() {
        MarketplaceSettings s = require();
        if (s.isMaintenanceMode()) throw new IllegalStateException("NexaMarket is temporarily in maintenance mode. Product submissions are unavailable.");
        if (!s.isProductSubmissionsEnabled()) throw new IllegalStateException("New product submissions are temporarily unavailable.");
    }

    @Transactional(readOnly = true)
    public void requireRegistrationAllowed(String role) {
        MarketplaceSettings s = require();
        if (s.isMaintenanceMode()) throw new IllegalStateException("NexaMarket is temporarily in maintenance mode. Registration is unavailable.");
        if ("SELLER".equals(role) && !s.isSellerRegistrationEnabled()) throw new IllegalStateException("New Seller registrations are temporarily unavailable.");
        if ("AGENT".equals(role) && !s.isAgentRegistrationEnabled()) throw new IllegalStateException("New Agent registrations are temporarily unavailable.");
    }

    private MarketplaceSettings require() {
        return repository.findById(SETTINGS_ID).orElseThrow(() -> new IllegalStateException("Marketplace settings are missing."));
    }

    private MarketplaceSettingsResponse response(MarketplaceSettings s) {
        return new MarketplaceSettingsResponse(
                s.getMinimumAgentPayout(), s.getReferralAttributionDays(), s.getReferralAttributionModel(),
                s.isOrderingEnabled(), s.isSellerRegistrationEnabled(),
                s.isAgentRegistrationEnabled(), s.isProductSubmissionsEnabled(), s.isMaintenanceMode(),
                s.getSupportEmail(), s.getSupportPhone(), s.getBuyerSupportMessage(), s.getUpdatedAt()
        );
    }

    private static String clean(String value) {
        if (value == null) return null;
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }
}
