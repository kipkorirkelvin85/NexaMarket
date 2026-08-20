package com.example.backend.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record Period(LocalDate from, LocalDate to, LocalDate previousFrom, LocalDate previousTo,
                         String granularity) {}
    public record Kpi(BigDecimal currentValue, BigDecimal previousValue, BigDecimal changePercent,
                      boolean comparable) {}
    public record TrendPoint(LocalDate period, BigDecimal gmv, BigDecimal platformRevenue,
                             long orders, long clicks, BigDecimal commission) {}
    public record StatusCount(String status, long count) {}
    public record CategoryMetric(Long categoryId, String category, long orders, long units,
                                 BigDecimal gmv, BigDecimal sharePercent) {}
    public record AgentNetwork(long referralClicks, long attributedOrders, BigDecimal conversionRate,
                               BigDecimal attributedGmv, BigDecimal commissions) {}
    public record AgentRank(Long agentId, String agent, String agentCode, long referralClicks,
                            long attributedOrders, BigDecimal conversionRate,
                            BigDecimal attributedGmv, BigDecimal commission) {}
    public record Fulfilment(BigDecimal averageFulfilmentHours, BigDecimal deliverySuccessRate,
                             BigDecimal failedDeliveryRate, long deliveredShipments,
                             long failedDeliveries) {}
    public record RefundHealth(long requests, long approved, long rejected, long pending,
                               long completed, BigDecimal refundRate, BigDecimal refundAmount) {}
    public record FinanceSummary(BigDecimal sellerSettlements, BigDecimal agentPayouts,
                                 long pendingSellerSettlements, long pendingAgentPayouts,
                                 long paidSellerSettlements, long paidAgentPayouts) {}
    public record ProductRank(Long productId, String product, String seller, long unitsSold,
                              BigDecimal gmv, BigDecimal refundRate) {}
    public record SellerRank(Long sellerId, String seller, long orders, BigDecimal gmv,
                             BigDecimal paidSettlements, BigDecimal pendingSettlements,
                             BigDecimal refundRate) {}

    public record AdminAnalytics(Period period, Kpi gmv, Kpi platformRevenue, Kpi orders,
                                 Kpi deliverySuccessRate, List<TrendPoint> gmvRevenueTrend,
                                 List<StatusCount> ordersByStatus,
                                 List<CategoryMetric> salesByCategory,
                                 AgentNetwork agentNetwork, List<TrendPoint> agentSalesTrend,
                                 List<AgentRank> topAgents, Fulfilment fulfilment,
                                 RefundHealth refunds, FinanceSummary finance,
                                 List<ProductRank> topProducts, List<SellerRank> topSellers,
                                 List<CategoryMetric> categoryRankings) {}

    public record SellerSummary(BigDecimal revenue, long orders, long unitsSold,
                                BigDecimal averageOrderValue, BigDecimal cancellationRate,
                                BigDecimal refundRate) {}
    public record AgentContribution(long attributedOrders, long nonAgentOrders,
                                    BigDecimal attributedSales, BigDecimal commissionCost) {}
    public record PromotingAgent(String agent, String agentCode, long orders,
                                 BigDecimal attributedGmv, BigDecimal commission) {}
    public record SellerAnalytics(Period period, SellerSummary summary,
                                  List<TrendPoint> trend, List<ProductRank> topProducts,
                                  AgentContribution agentContribution,
                                  List<PromotingAgent> topPromotingAgents,
                                  Fulfilment fulfilment) {}

    public record AgentSummary(BigDecimal availableBalance, BigDecimal pendingEarnings,
                               BigDecimal lifetimeEarnings, long referralClicks,
                               long attributedOrders, long successfulSales,
                               BigDecimal conversionRate) {}
    public record CommissionBreakdown(Long id, String label, long orders,
                                      BigDecimal attributedGmv, BigDecimal commission) {}
    public record AgentPerformance(Period period, AgentSummary summary,
                                   List<TrendPoint> trend,
                                   List<CommissionBreakdown> commissionByProduct,
                                   List<CommissionBreakdown> commissionByCategory,
                                   List<CommissionBreakdown> topProducts) {}
}
