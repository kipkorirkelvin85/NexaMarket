package com.example.backend.finance.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AdminFinanceOversightDtos {
    private AdminFinanceOversightDtos() {}

    public record Overview(
            BigDecimal commissionPending,
            BigDecimal commissionAvailable,
            BigDecimal commissionPaid,
            BigDecimal commissionReversed,
            BigDecimal payoutRequested,
            BigDecimal payoutProcessing,
            BigDecimal payoutPaid,
            BigDecimal payoutFailed,
            BigDecimal settlementRequested,
            BigDecimal settlementProcessing,
            BigDecimal settlementPaid,
            BigDecimal settlementFailed,
            long failedPayoutCount,
            long failedSettlementCount,
            long reversedCommissionCount,
            long processingExceptionCount
    ) {}

    public record WalletRow(
            Long agentId,
            String agentCode,
            String displayName,
            BigDecimal availableBalance,
            BigDecimal pendingEarnings,
            BigDecimal lifetimeAvailable,
            BigDecimal paidOut,
            long ledgerEntries,
            Instant lastActivityAt
    ) {}

    public record EventRow(Long id, String eventType, String note, Instant occurredAt) {}

    public record PayoutDetail(
            Long id, Long agentId, String agentCode, String agentName,
            BigDecimal amount, String currency, String destinationType, String destinationReference,
            String status, String provider, String providerReference, String failureCode, String failureMessage,
            Instant requestedAt, Instant processingAt, Instant paidAt, Instant failedAt, Instant cancelledAt,
            List<Long> commissionIds, List<EventRow> events
    ) {}

    public record SettlementDetail(
            Long id, Long sellerOrderId, Long orderId, Long sellerId, String sellerName,
            BigDecimal amount, String currency, String destinationType, String destinationReference,
            String status, String provider, String providerReference, String failureCode, String failureMessage,
            Instant requestedAt, Instant processingAt, Instant paidAt, Instant failedAt,
            List<EventRow> events
    ) {}

    public record CommissionDetail(
            Long id, Long sellerOrderId, Long orderId, Long agentId, String agentCode, String agentName,
            String referralCode, BigDecimal amount, String currency, String status,
            Instant confirmedAt, Instant availableAt, Instant paidAt, Instant cancelledAt, Instant reversedAt, Instant createdAt,
            List<EventRow> events
    ) {}
}
