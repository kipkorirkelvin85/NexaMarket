package com.example.backend.finance.engine.dto;

import com.example.backend.finance.engine.CollectionStatus;
import com.example.backend.finance.engine.SettlementStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record FinancialSnapshotResponse(
 Long id,Long sellerOrderId,Long orderId,String orderNumber,String sellerName,
 BigDecimal productSubtotal,BigDecimal shippingFee,BigDecimal buyerTotal,
 BigDecimal agentCommission,BigDecimal platformFee,BigDecimal sellerProductAmount,
 BigDecimal processingFee,BigDecimal refundAmount,BigDecimal netCollected,
 CollectionStatus collectionStatus,SettlementStatus settlementStatus,
 Instant deliveredAt,Instant paidAt,Instant eligibleAt,Instant settledAt,
 List<FinancialEventResponse> events,Instant createdAt,Instant updatedAt
){}
