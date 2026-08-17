package com.example.backend.finance.dto;
import java.math.BigDecimal;
public record SellerOrderFinancialResponse(
    Long sellerOrderId, Long orderId, String orderNumber, String sellerName,
    BigDecimal itemSubtotal, BigDecimal agentCommissionAmount, BigDecimal platformFeeAmount,
    BigDecimal sellerProductAmount, BigDecimal shippingAmount, BigDecimal buyerFacingSellerTotal
){}
