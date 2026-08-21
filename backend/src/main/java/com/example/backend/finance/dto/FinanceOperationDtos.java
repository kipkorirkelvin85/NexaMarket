package com.example.backend.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public final class FinanceOperationDtos {
    private FinanceOperationDtos() {}
    public record DestinationRequest(@NotBlank String destinationType,@NotBlank String destinationReference){}
    public record PayoutRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,@NotBlank String destinationType,@NotBlank String destinationReference){}
    public record ProviderResultRequest(String provider,String providerReference,String failureCode,String failureMessage){}
    public record SettlementResponse(Long id,Long sellerOrderId,Long sellerId,BigDecimal amount,String currency,String destinationType,String destinationReference,String status,String provider,String providerReference,String failureCode,String failureMessage,Instant requestedAt,Instant processingAt,Instant paidAt,Instant failedAt){}
    public record CommissionResponse(Long id,Long sellerOrderId,Long orderId,Long agentId,String agentCode,String referralCode,BigDecimal amount,String currency,String status,Instant confirmedAt,Instant availableAt,Instant paidAt,Instant cancelledAt,Instant reversedAt,Instant createdAt){}
    public record AgentCommissionBreakdownResponse(
        Long id,
        Long sellerOrderId,
        Long orderId,
        BigDecimal amount,
        String currency,
        String status,
        String displayStatus,
        BigDecimal paidAmount,
        BigDecimal reservedAmount,
        BigDecimal remainingAmount,
        Instant confirmedAt,
        Instant availableAt,
        Instant paidAt,
        Instant createdAt
    ){}
    public record WalletEntryResponse(Long id,String type,BigDecimal amount,String currency,String reference,String note,Instant occurredAt){}
    public record WalletSummaryResponse(BigDecimal availableBalance,BigDecimal pendingEarnings,BigDecimal lifetimeAvailable,BigDecimal paidOut){}
    public record PayoutResponse(Long id,BigDecimal amount,String currency,String destinationType,String destinationReference,String status,String provider,String providerReference,String failureCode,String failureMessage,Instant requestedAt,Instant processingAt,Instant paidAt,Instant failedAt,Instant cancelledAt){}
}
