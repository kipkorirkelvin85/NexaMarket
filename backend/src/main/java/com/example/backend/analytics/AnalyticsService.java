package com.example.backend.analytics;

import com.example.backend.analytics.dto.AnalyticsDtos.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private final AnalyticsRepository repository;

    public AnalyticsService(AnalyticsRepository repository) {
        this.repository = repository;
    }

    public AdminAnalytics admin(LocalDate from, LocalDate to) {
        AnalyticsRange range = AnalyticsRange.resolve(from, to);
        Map<String, Object> currentFinancial = financialTotals(range.current());
        Map<String, Object> previousFinancial = financialTotals(range.previous());
        long currentOrders = marketplaceOrderCount(range.current());
        long previousOrders = marketplaceOrderCount(range.previous());
        Fulfilment fulfilment = fulfilment(range.current(), null);
        Fulfilment previousFulfilment = fulfilment(range.previous(), null);

        return new AdminAnalytics(
                range.dto(),
                kpi(bd(currentFinancial, "gmv"), bd(previousFinancial, "gmv")),
                kpi(bd(currentFinancial, "platform_revenue"), bd(previousFinancial, "platform_revenue")),
                kpi(BigDecimal.valueOf(currentOrders), BigDecimal.valueOf(previousOrders)),
                kpi(fulfilment.deliverySuccessRate(), previousFulfilment.deliverySuccessRate()),
                financialTrend(range, null),
                orderStatuses(range),
                categories(range, null, 10),
                agentNetwork(range),
                agentTrend(range, null),
                topAgents(range, 10),
                fulfilment,
                refundHealth(range, null),
                finance(range),
                topProducts(range, null, 10),
                topSellers(range, 10),
                categories(range, null, 50)
        );
    }

    public SellerAnalytics seller(Jwt jwt, LocalDate from, LocalDate to) {
        long sellerId = profileId("seller_profiles", jwt);
        AnalyticsRange range = AnalyticsRange.resolve(from, to);
        MapSqlParameterSource parameters = range.currentWith("sellerId", sellerId);
        Map<String, Object> totals = repository.one("""
                SELECT COALESCE(SUM(fs.seller_product_amount),0) revenue,
                       COUNT(*) orders,
                       COALESCE(SUM(oi.units),0) units,
                       COALESCE(AVG(fs.buyer_total),0) average_order_value
                FROM financial_snapshots fs
                JOIN seller_orders so ON so.id=fs.seller_order_id
                LEFT JOIN (SELECT seller_order_id, SUM(quantity) units FROM order_items GROUP BY seller_order_id) oi
                       ON oi.seller_order_id=so.id
                WHERE so.seller_id=:sellerId AND fs.paid_at>=:from AND fs.paid_at<:to
                """, parameters);
        long created = repository.count("SELECT COUNT(*) FROM seller_orders WHERE seller_id=:sellerId AND created_at>=:from AND created_at<:to", parameters);
        long cancelled = repository.count("SELECT COUNT(*) FROM seller_orders WHERE seller_id=:sellerId AND status='CANCELLED' AND created_at>=:from AND created_at<:to", parameters);
        RefundHealth refunds = refundHealth(range, sellerId);
        SellerSummary summary = new SellerSummary(
                bd(totals, "revenue"), lng(totals, "orders"), lng(totals, "units"),
                bd(totals, "average_order_value"), percent(cancelled, created), refunds.refundRate());
        return new SellerAnalytics(range.dto(), summary, financialTrend(range, sellerId),
                topProducts(range, sellerId, 10), sellerAgentContribution(range, sellerId),
                promotingAgents(range, sellerId), fulfilment(parameters, sellerId));
    }

    public AgentPerformance agent(Jwt jwt, LocalDate from, LocalDate to) {
        long agentId = profileId("agent_profiles", jwt);
        AnalyticsRange range = AnalyticsRange.resolve(from, to);
        MapSqlParameterSource p = range.currentWith("agentId", agentId);
        Map<String, Object> wallet = repository.one("""
                SELECT COALESCE((SELECT SUM(amount) FROM agent_wallet_entries WHERE agent_id=:agentId),0) available_balance,
                       COALESCE((SELECT SUM(amount) FROM agent_commissions WHERE agent_id=:agentId AND status IN ('PENDING','CONFIRMED')),0) pending_earnings,
                       COALESCE((SELECT SUM(amount) FROM agent_commissions WHERE agent_id=:agentId AND available_at IS NOT NULL),0) lifetime_earnings
                """, p);
        long clicks = repository.count("""
                SELECT COUNT(*) FROM referral_clicks rc
                JOIN referral_links rl ON rl.id=rc.referral_link_id
                JOIN agent_promotions ap ON ap.id=rl.promotion_id
                WHERE ap.agent_id=:agentId AND rc.clicked_at>=:from AND rc.clicked_at<:to
                """, p);
        long attributedOrders = repository.count("""
                SELECT COUNT(DISTINCT o.id) FROM orders o
                JOIN referral_clicks rc ON rc.id=o.referral_click_id
                JOIN referral_links rl ON rl.id=rc.referral_link_id
                JOIN agent_promotions ap ON ap.id=rl.promotion_id
                WHERE ap.agent_id=:agentId AND o.created_at>=:from AND o.created_at<:to
                """, p);
        long successfulSales = repository.count("""
                SELECT COUNT(DISTINCT ac.marketplace_order_id) FROM agent_commissions ac
                JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                WHERE ac.agent_id=:agentId AND fs.paid_at>=:from AND fs.paid_at<:to
                  AND ac.status NOT IN ('CANCELLED','REVERSED')
                """, p);
        AgentSummary summary = new AgentSummary(bd(wallet, "available_balance"), bd(wallet, "pending_earnings"),
                bd(wallet, "lifetime_earnings"), clicks, attributedOrders, successfulSales,
                percent(attributedOrders, clicks));
        return new AgentPerformance(range.dto(), summary, agentTrend(range, agentId),
                commissionBreakdown(range, agentId, false), commissionBreakdown(range, agentId, true),
                commissionBreakdown(range, agentId, false));
    }

    private Map<String, Object> financialTotals(MapSqlParameterSource p) {
        return repository.one("""
                SELECT COALESCE(SUM(buyer_total),0) gmv,
                       COALESCE(SUM(platform_fee),0) platform_revenue
                FROM financial_snapshots
                WHERE paid_at>=:from AND paid_at<:to
                """, p);
    }

    private long marketplaceOrderCount(MapSqlParameterSource p) {
        return repository.count("SELECT COUNT(*) FROM orders WHERE created_at>=:from AND created_at<:to", p);
    }

    private List<TrendPoint> financialTrend(AnalyticsRange range, Long sellerId) {
        String bucket = range.bucket("fs.paid_at");
        MapSqlParameterSource p = range.current();
        String scope = "";
        String valueExpression = "fs.buyer_total";
        if (sellerId != null) {
            p.addValue("sellerId", sellerId);
            scope = " AND so.seller_id=:sellerId";
            valueExpression = "fs.seller_product_amount";
        }
        return repository.rows("""
                SELECT %s period, COALESCE(SUM(%s),0) gmv,
                       COALESCE(SUM(fs.platform_fee),0) platform_revenue,
                       COUNT(DISTINCT so.order_id) orders
                FROM financial_snapshots fs
                JOIN seller_orders so ON so.id=fs.seller_order_id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                GROUP BY period ORDER BY period
                """.formatted(bucket, valueExpression, scope), p).stream()
                .map(row -> new TrendPoint(date(row, "period"), bd(row, "gmv"),
                        bd(row, "platform_revenue"), lng(row, "orders"), 0, BigDecimal.ZERO))
                .toList();
    }

    private List<StatusCount> orderStatuses(AnalyticsRange range) {
        return repository.rows("""
                SELECT status, COUNT(*) total FROM orders
                WHERE created_at>=:from AND created_at<:to GROUP BY status ORDER BY total DESC
                """, range.current()).stream()
                .map(row -> new StatusCount(str(row, "status"), lng(row, "total"))).toList();
    }

    private List<CategoryMetric> categories(AnalyticsRange range, Long sellerId, int limit) {
        // Order items preserve historical quantity/name/price, but the schema has no
        // category snapshot. Monetary values remain historical; category labels use
        // the product's current category relationship until a future snapshot exists.
        MapSqlParameterSource p = range.current().addValue("limit", limit);
        String scope = "";
        if (sellerId != null) { p.addValue("sellerId", sellerId); scope = " AND so.seller_id=:sellerId"; }
        List<Map<String, Object>> rows = repository.rows("""
                SELECT c.id category_id, c.name category, COUNT(DISTINCT so.order_id) orders,
                       SUM(oi.quantity) units, SUM(oi.line_subtotal) gmv
                FROM order_items oi
                JOIN seller_orders so ON so.id=oi.seller_order_id
                JOIN financial_snapshots fs ON fs.seller_order_id=so.id
                JOIN products p ON p.id=oi.product_id
                JOIN categories c ON c.id=p.category_id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                GROUP BY c.id,c.name ORDER BY gmv DESC LIMIT :limit
                """.formatted(scope), p);
        BigDecimal total = repository.decimal("""
                SELECT COALESCE(SUM(oi.line_subtotal),0) FROM order_items oi
                JOIN seller_orders so ON so.id=oi.seller_order_id
                JOIN financial_snapshots fs ON fs.seller_order_id=so.id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                """.formatted(scope), p);
        return rows.stream().map(row -> new CategoryMetric(lng(row, "category_id"), str(row, "category"),
                lng(row, "orders"), lng(row, "units"), bd(row, "gmv"), percent(bd(row, "gmv"), total))).toList();
    }

    private AgentNetwork agentNetwork(AnalyticsRange range) {
        MapSqlParameterSource p = range.current();
        long clicks = repository.count("SELECT COUNT(*) FROM referral_clicks WHERE clicked_at>=:from AND clicked_at<:to", p);
        long orders = repository.count("SELECT COUNT(*) FROM orders WHERE referral_click_id IS NOT NULL AND created_at>=:from AND created_at<:to", p);
        Map<String, Object> money = repository.one("""
                SELECT COALESCE(SUM(fs.buyer_total),0) attributed_gmv,
                       COALESCE(SUM(ac.amount),0) commissions
                FROM agent_commissions ac JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to AND ac.status NOT IN ('CANCELLED','REVERSED')
                """, p);
        return new AgentNetwork(clicks, orders, percent(orders, clicks),
                bd(money, "attributed_gmv"), bd(money, "commissions"));
    }

    private List<TrendPoint> agentTrend(AnalyticsRange range, Long agentId) {
        String bucket = range.bucket("d.period_time");
        MapSqlParameterSource p = range.current();
        String clickScope = agentId == null ? "" : " AND ap.agent_id=:agentId";
        String saleScope = agentId == null ? "" : " AND ac.agent_id=:agentId";
        if (agentId != null) p.addValue("agentId", agentId);
        return repository.rows("""
                SELECT %s period, SUM(d.orders) orders, SUM(d.clicks) clicks,
                       SUM(d.gmv) gmv, SUM(d.commission) commission
                FROM (
                    SELECT rc.clicked_at period_time, 0 orders, 1 clicks, 0 gmv, 0 commission
                    FROM referral_clicks rc
                    JOIN referral_links rl ON rl.id=rc.referral_link_id
                    JOIN agent_promotions ap ON ap.id=rl.promotion_id
                    WHERE rc.clicked_at>=:from AND rc.clicked_at<:to %s
                    UNION ALL
                    SELECT fs.paid_at period_time, 1 orders, 0 clicks, fs.buyer_total gmv, ac.amount commission
                    FROM agent_commissions ac JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                    WHERE fs.paid_at>=:from AND fs.paid_at<:to
                      AND ac.status NOT IN ('CANCELLED','REVERSED') %s
                ) d GROUP BY period ORDER BY period
                """.formatted(bucket, clickScope, saleScope), p).stream()
                .map(row -> new TrendPoint(date(row, "period"), bd(row, "gmv"), BigDecimal.ZERO,
                        lng(row, "orders"), lng(row, "clicks"), bd(row, "commission"))).toList();
    }

    private List<AgentRank> topAgents(AnalyticsRange range, int limit) {
        MapSqlParameterSource p = range.current().addValue("limit", limit);
        return repository.rows("""
                SELECT a.id agent_id,a.display_name agent,a.agent_code,
                       COALESCE(cl.clicks,0) referral_clicks,COALESCE(ao.orders,0) attributed_orders,
                       COALESCE(sales.gmv,0) attributed_gmv,COALESCE(sales.commission,0) commission
                FROM agent_profiles a
                LEFT JOIN (SELECT ap.agent_id,COUNT(*) clicks FROM referral_clicks rc
                    JOIN referral_links rl ON rl.id=rc.referral_link_id JOIN agent_promotions ap ON ap.id=rl.promotion_id
                    WHERE rc.clicked_at>=:from AND rc.clicked_at<:to GROUP BY ap.agent_id) cl ON cl.agent_id=a.id
                LEFT JOIN (SELECT ap.agent_id,COUNT(DISTINCT o.id) orders FROM orders o
                    JOIN referral_clicks rc ON rc.id=o.referral_click_id JOIN referral_links rl ON rl.id=rc.referral_link_id
                    JOIN agent_promotions ap ON ap.id=rl.promotion_id
                    WHERE o.created_at>=:from AND o.created_at<:to GROUP BY ap.agent_id) ao ON ao.agent_id=a.id
                LEFT JOIN (SELECT ac.agent_id,SUM(fs.buyer_total) gmv,SUM(ac.amount) commission
                    FROM agent_commissions ac JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                    WHERE fs.paid_at>=:from AND fs.paid_at<:to AND ac.status NOT IN ('CANCELLED','REVERSED')
                    GROUP BY ac.agent_id) sales ON sales.agent_id=a.id
                WHERE COALESCE(cl.clicks,0)>0 OR COALESCE(ao.orders,0)>0 OR COALESCE(sales.gmv,0)>0
                ORDER BY attributed_gmv DESC,attributed_orders DESC LIMIT :limit
                """, p).stream().map(row -> {
                    long clicks = lng(row, "referral_clicks"), orders = lng(row, "attributed_orders");
                    return new AgentRank(lng(row, "agent_id"), str(row, "agent"), str(row, "agent_code"),
                            clicks, orders, percent(orders, clicks), bd(row, "attributed_gmv"), bd(row, "commission"));
                }).toList();
    }

    private Fulfilment fulfilment(MapSqlParameterSource p, Long sellerId) {
        // Fulfilment starts at the authoritative financial paid_at timestamp and ends
        // at the first READY_FOR_PICKUP shipment event. Delivery success is DELIVERED /
        // (DELIVERED + FAILED_DELIVERY), scoped by the terminal shipment update time.
        String scope = sellerId == null ? "" : " AND so.seller_id=:sellerId";
        Map<String, Object> row = repository.one("""
                SELECT AVG(TIMESTAMPDIFF(MINUTE,fs.paid_at,ready.ready_at))/60 average_hours
                FROM financial_snapshots fs JOIN seller_orders so ON so.id=fs.seller_order_id
                JOIN shipments s ON s.seller_order_id=so.id
                JOIN (SELECT shipment_id,MIN(occurred_at) ready_at FROM shipment_events
                      WHERE status='READY_FOR_PICKUP' GROUP BY shipment_id) ready ON ready.shipment_id=s.id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to AND ready.ready_at>=fs.paid_at %s
                """.formatted(scope), p);
        Map<String, Object> terminal = repository.one("""
                SELECT SUM(CASE WHEN s.status='DELIVERED' THEN 1 ELSE 0 END) delivered,
                       SUM(CASE WHEN s.status='FAILED_DELIVERY' THEN 1 ELSE 0 END) failed
                FROM shipments s JOIN seller_orders so ON so.id=s.seller_order_id
                WHERE s.updated_at>=:from AND s.updated_at<:to
                  AND s.status IN ('DELIVERED','FAILED_DELIVERY') %s
                """.formatted(scope), p);
        long delivered = lng(terminal, "delivered"), failed = lng(terminal, "failed");
        return new Fulfilment(nullableBd(row, "average_hours"), percent(delivered, delivered + failed),
                percent(failed, delivered + failed), delivered, failed);
    }

    private RefundHealth refundHealth(AnalyticsRange range, Long sellerId) {
        // Primary refund rate is count-based and cohort-safe: paid marketplace/seller
        // orders in the selected period with a COMPLETED allocation / all paid orders
        // in that same period. Request status counts instead use requested_at.
        MapSqlParameterSource p = range.current();
        String requestJoin = "";
        String requestScope = "";
        String cohortJoin = "";
        String cohortScope = "";
        if (sellerId != null) {
            p.addValue("sellerId", sellerId);
            requestJoin = " JOIN refund_seller_allocations rsa ON rsa.refund_request_id=rr.id JOIN seller_orders rso ON rso.id=rsa.seller_order_id";
            requestScope = " AND rso.seller_id=:sellerId";
            cohortJoin = " JOIN seller_orders so ON so.id=fs.seller_order_id";
            cohortScope = " AND so.seller_id=:sellerId";
        }
        Map<String, Object> statuses = repository.one("""
                SELECT COUNT(DISTINCT rr.id) requests,
                  COUNT(DISTINCT CASE WHEN rr.status IN ('APPROVED','PROCESSING','COMPLETED') THEN rr.id END) approved,
                  COUNT(DISTINCT CASE WHEN rr.status='REJECTED' THEN rr.id END) rejected,
                  COUNT(DISTINCT CASE WHEN rr.status IN ('REQUESTED','UNDER_REVIEW') THEN rr.id END) pending,
                  COUNT(DISTINCT CASE WHEN rr.status='COMPLETED' THEN rr.id END) completed
                FROM refund_requests rr %s
                WHERE rr.requested_at>=:from AND rr.requested_at<:to %s
                """.formatted(requestJoin, requestScope), p);
        BigDecimal amount = repository.decimal("""
                SELECT COALESCE(SUM(x.approved_amount),0) FROM (
                  SELECT DISTINCT rr.id,rr.approved_amount FROM refund_requests rr %s
                  WHERE rr.status='COMPLETED' AND rr.completed_at>=:from AND rr.completed_at<:to %s
                ) x
                """.formatted(requestJoin, requestScope), p);
        long eligible = repository.count("""
                SELECT COUNT(DISTINCT %s) FROM financial_snapshots fs %s
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                """.formatted(sellerId == null ? "so2.order_id" : "fs.seller_order_id",
                sellerId == null ? " JOIN seller_orders so2 ON so2.id=fs.seller_order_id" : cohortJoin, cohortScope), p);
        long refunded = repository.count("""
                SELECT COUNT(DISTINCT %s) FROM financial_snapshots fs %s
                JOIN refund_seller_allocations rsa ON rsa.financial_snapshot_id=fs.id
                JOIN refund_requests rr ON rr.id=rsa.refund_request_id AND rr.status='COMPLETED'
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                """.formatted(sellerId == null ? "so2.order_id" : "fs.seller_order_id",
                sellerId == null ? " JOIN seller_orders so2 ON so2.id=fs.seller_order_id" : cohortJoin, cohortScope), p);
        return new RefundHealth(lng(statuses, "requests"), lng(statuses, "approved"),
                lng(statuses, "rejected"), lng(statuses, "pending"), lng(statuses, "completed"),
                percent(refunded, eligible), amount);
    }

    private FinanceSummary finance(AnalyticsRange range) {
        MapSqlParameterSource p = range.current();
        Map<String, Object> settlements = repository.one("""
                SELECT COALESCE(SUM(amount),0) total,
                  SUM(CASE WHEN status IN ('REQUESTED','PROCESSING') THEN 1 ELSE 0 END) pending,
                  SUM(CASE WHEN status='PAID' THEN 1 ELSE 0 END) paid
                FROM seller_settlements WHERE requested_at>=:from AND requested_at<:to
                """, p);
        Map<String, Object> payouts = repository.one("""
                SELECT COALESCE(SUM(amount),0) total,
                  SUM(CASE WHEN status IN ('REQUESTED','PROCESSING') THEN 1 ELSE 0 END) pending,
                  SUM(CASE WHEN status='PAID' THEN 1 ELSE 0 END) paid
                FROM agent_payouts WHERE requested_at>=:from AND requested_at<:to
                """, p);
        return new FinanceSummary(bd(settlements, "total"), bd(payouts, "total"),
                lng(settlements, "pending"), lng(payouts, "pending"),
                lng(settlements, "paid"), lng(payouts, "paid"));
    }

    private List<ProductRank> topProducts(AnalyticsRange range, Long sellerId, int limit) {
        MapSqlParameterSource p = range.current().addValue("limit", limit);
        String scope = "";
        if (sellerId != null) { p.addValue("sellerId", sellerId); scope = " AND so.seller_id=:sellerId"; }
        return repository.rows("""
                SELECT oi.product_id,MAX(oi.product_name) product,MAX(oi.seller_name) seller,
                       SUM(oi.quantity) units_sold,SUM(oi.line_subtotal) gmv
                FROM order_items oi JOIN seller_orders so ON so.id=oi.seller_order_id
                JOIN financial_snapshots fs ON fs.seller_order_id=so.id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to %s
                GROUP BY oi.product_id ORDER BY gmv DESC LIMIT :limit
                """.formatted(scope), p).stream()
                .map(row -> new ProductRank(lng(row, "product_id"), str(row, "product"), str(row, "seller"),
                        lng(row, "units_sold"), bd(row, "gmv"), null)).toList();
    }

    private List<SellerRank> topSellers(AnalyticsRange range, int limit) {
        MapSqlParameterSource p = range.current().addValue("limit", limit);
        return repository.rows("""
                SELECT sp.id seller_id,sp.business_name seller,COUNT(*) orders,SUM(fs.buyer_total) gmv,
                  COALESCE(SUM(ss.paid_amount),0) paid_settlements,
                  COALESCE(SUM(ss.pending_amount),0) pending_settlements,
                  SUM(CASE WHEN refunded.financial_snapshot_id IS NOT NULL THEN 1 ELSE 0 END) refunded_orders
                FROM financial_snapshots fs JOIN seller_orders so ON so.id=fs.seller_order_id
                JOIN seller_profiles sp ON sp.id=so.seller_id
                LEFT JOIN (SELECT financial_snapshot_id,
                    SUM(CASE WHEN status='PAID' THEN amount ELSE 0 END) paid_amount,
                    SUM(CASE WHEN status IN ('REQUESTED','PROCESSING') THEN amount ELSE 0 END) pending_amount
                    FROM seller_settlements GROUP BY financial_snapshot_id) ss ON ss.financial_snapshot_id=fs.id
                LEFT JOIN (SELECT DISTINCT rsa.financial_snapshot_id FROM refund_seller_allocations rsa
                    JOIN refund_requests rr ON rr.id=rsa.refund_request_id WHERE rr.status='COMPLETED') refunded
                    ON refunded.financial_snapshot_id=fs.id
                WHERE fs.paid_at>=:from AND fs.paid_at<:to
                GROUP BY sp.id,sp.business_name ORDER BY gmv DESC LIMIT :limit
                """, p).stream().map(row -> new SellerRank(lng(row, "seller_id"), str(row, "seller"),
                        lng(row, "orders"), bd(row, "gmv"), bd(row, "paid_settlements"),
                        bd(row, "pending_settlements"), percent(lng(row, "refunded_orders"), lng(row, "orders")))).toList();
    }

    private AgentContribution sellerAgentContribution(AnalyticsRange range, long sellerId) {
        MapSqlParameterSource p = range.currentWith("sellerId", sellerId);
        Map<String, Object> row = repository.one("""
                SELECT SUM(CASE WHEN ac.id IS NOT NULL THEN 1 ELSE 0 END) attributed_orders,
                       SUM(CASE WHEN ac.id IS NULL THEN 1 ELSE 0 END) non_agent_orders,
                       COALESCE(SUM(CASE WHEN ac.id IS NOT NULL THEN fs.buyer_total ELSE 0 END),0) attributed_sales,
                       COALESCE(SUM(ac.amount),0) commission_cost
                FROM financial_snapshots fs JOIN seller_orders so ON so.id=fs.seller_order_id
                LEFT JOIN agent_commissions ac ON ac.financial_snapshot_id=fs.id AND ac.status NOT IN ('CANCELLED','REVERSED')
                WHERE so.seller_id=:sellerId AND fs.paid_at>=:from AND fs.paid_at<:to
                """, p);
        return new AgentContribution(lng(row, "attributed_orders"), lng(row, "non_agent_orders"),
                bd(row, "attributed_sales"), bd(row, "commission_cost"));
    }

    private List<PromotingAgent> promotingAgents(AnalyticsRange range, long sellerId) {
        MapSqlParameterSource p = range.currentWith("sellerId", sellerId).addValue("limit", 10);
        return repository.rows("""
                SELECT ap.display_name agent,ap.agent_code,COUNT(*) orders,
                       SUM(fs.buyer_total) attributed_gmv,SUM(ac.amount) commission
                FROM agent_commissions ac JOIN agent_profiles ap ON ap.id=ac.agent_id
                JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                JOIN seller_orders so ON so.id=ac.seller_order_id
                WHERE so.seller_id=:sellerId AND fs.paid_at>=:from AND fs.paid_at<:to
                  AND ac.status NOT IN ('CANCELLED','REVERSED')
                GROUP BY ap.id,ap.display_name,ap.agent_code ORDER BY attributed_gmv DESC LIMIT :limit
                """, p).stream().map(row -> new PromotingAgent(str(row, "agent"), str(row, "agent_code"),
                        lng(row, "orders"), bd(row, "attributed_gmv"), bd(row, "commission"))).toList();
    }

    private List<CommissionBreakdown> commissionBreakdown(AnalyticsRange range, long agentId, boolean category) {
        MapSqlParameterSource p = range.currentWith("agentId", agentId).addValue("limit", 10);
        String id = category ? "c.id" : "p.id";
        String label = category ? "c.name" : "p.name";
        return repository.rows("""
                SELECT %s item_id,%s label,COUNT(DISTINCT ac.marketplace_order_id) orders,
                       SUM(fs.buyer_total) attributed_gmv,SUM(ac.amount) commission
                FROM agent_commissions ac JOIN financial_snapshots fs ON fs.id=ac.financial_snapshot_id
                JOIN orders o ON o.id=ac.marketplace_order_id
                JOIN products p ON p.id=o.attributed_product_id
                JOIN categories c ON c.id=p.category_id
                WHERE ac.agent_id=:agentId AND fs.paid_at>=:from AND fs.paid_at<:to
                  AND ac.status NOT IN ('CANCELLED','REVERSED')
                GROUP BY %s,%s ORDER BY commission DESC LIMIT :limit
                """.formatted(id, label, id, label), p).stream()
                .map(row -> new CommissionBreakdown(lng(row, "item_id"), str(row, "label"),
                        lng(row, "orders"), bd(row, "attributed_gmv"), bd(row, "commission"))).toList();
    }

    private long profileId(String table, Jwt jwt) {
        if (!table.equals("seller_profiles") && !table.equals("agent_profiles")) throw new IllegalArgumentException("Invalid profile scope.");
        List<Map<String, Object>> rows = repository.rows("SELECT id FROM " + table + " WHERE user_id=:userId",
                new MapSqlParameterSource("userId", Long.valueOf(jwt.getSubject())));
        if (rows.isEmpty()) throw new ResourceNotFoundException("Analytics profile not found.");
        return lng(rows.getFirst(), "id");
    }

    private static Kpi kpi(BigDecimal current, BigDecimal previous) {
        boolean comparable = previous.compareTo(BigDecimal.ZERO) != 0;
        return new Kpi(current, previous, comparable ? current.subtract(previous)
                .divide(previous, 6, RoundingMode.HALF_UP).multiply(ONE_HUNDRED)
                .setScale(2, RoundingMode.HALF_UP) : null, comparable);
    }

    private static BigDecimal percent(long numerator, long denominator) {
        return denominator == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(numerator)
                .multiply(ONE_HUNDRED).divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal percent(BigDecimal numerator, BigDecimal denominator) {
        return denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : numerator.multiply(ONE_HUNDRED).divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal bd(Map<String, Object> row, String key) {
        BigDecimal value = nullableBd(row, key); return value == null ? BigDecimal.ZERO : value;
    }
    private static BigDecimal nullableBd(Map<String, Object> row, String key) {
        Object value = row.get(key); if (value == null) return null;
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }
    private static long lng(Map<String, Object> row, String key) {
        Object value = row.get(key); return value == null ? 0 : ((Number) value).longValue();
    }
    private static String str(Map<String, Object> row, String key) {
        Object value = row.get(key); return value == null ? "" : value.toString();
    }
    private static LocalDate date(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value instanceof Date date) return date.toLocalDate();
        if (value instanceof LocalDate date) return date;
        return LocalDate.parse(value.toString());
    }
}
