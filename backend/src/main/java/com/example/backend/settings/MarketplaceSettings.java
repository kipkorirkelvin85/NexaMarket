package com.example.backend.settings;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "marketplace_settings")
public class MarketplaceSettings {
    @Id
    private Long id;

    @Column(name = "minimum_agent_payout", nullable = false, precision = 19, scale = 2)
    private BigDecimal minimumAgentPayout;

    @Column(name = "referral_attribution_days", nullable = false)
    private int referralAttributionDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "referral_attribution_model", nullable = false, length = 30)
    private ReferralAttributionModel referralAttributionModel;

    @Column(name = "ordering_enabled", nullable = false)
    private boolean orderingEnabled;

    @Column(name = "seller_registration_enabled", nullable = false)
    private boolean sellerRegistrationEnabled;

    @Column(name = "agent_registration_enabled", nullable = false)
    private boolean agentRegistrationEnabled;

    @Column(name = "product_submissions_enabled", nullable = false)
    private boolean productSubmissionsEnabled;

    @Column(name = "maintenance_mode", nullable = false)
    private boolean maintenanceMode;

    @Column(name = "support_email")
    private String supportEmail;

    @Column(name = "support_phone")
    private String supportPhone;

    @Column(name = "buyer_support_message", length = 1000)
    private String buyerSupportMessage;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getMinimumAgentPayout() { return minimumAgentPayout; }
    public void setMinimumAgentPayout(BigDecimal minimumAgentPayout) { this.minimumAgentPayout = minimumAgentPayout; }
    public int getReferralAttributionDays() { return referralAttributionDays; }
    public void setReferralAttributionDays(int referralAttributionDays) { this.referralAttributionDays = referralAttributionDays; }
    public ReferralAttributionModel getReferralAttributionModel() { return referralAttributionModel; }
    public void setReferralAttributionModel(ReferralAttributionModel referralAttributionModel) { this.referralAttributionModel = referralAttributionModel; }
    public boolean isOrderingEnabled() { return orderingEnabled; }
    public void setOrderingEnabled(boolean orderingEnabled) { this.orderingEnabled = orderingEnabled; }
    public boolean isSellerRegistrationEnabled() { return sellerRegistrationEnabled; }
    public void setSellerRegistrationEnabled(boolean sellerRegistrationEnabled) { this.sellerRegistrationEnabled = sellerRegistrationEnabled; }
    public boolean isAgentRegistrationEnabled() { return agentRegistrationEnabled; }
    public void setAgentRegistrationEnabled(boolean agentRegistrationEnabled) { this.agentRegistrationEnabled = agentRegistrationEnabled; }
    public boolean isProductSubmissionsEnabled() { return productSubmissionsEnabled; }
    public void setProductSubmissionsEnabled(boolean productSubmissionsEnabled) { this.productSubmissionsEnabled = productSubmissionsEnabled; }
    public boolean isMaintenanceMode() { return maintenanceMode; }
    public void setMaintenanceMode(boolean maintenanceMode) { this.maintenanceMode = maintenanceMode; }
    public String getSupportEmail() { return supportEmail; }
    public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
    public String getSupportPhone() { return supportPhone; }
    public void setSupportPhone(String supportPhone) { this.supportPhone = supportPhone; }
    public String getBuyerSupportMessage() { return buyerSupportMessage; }
    public void setBuyerSupportMessage(String buyerSupportMessage) { this.buyerSupportMessage = buyerSupportMessage; }
    public Instant getUpdatedAt() { return updatedAt; }
}
