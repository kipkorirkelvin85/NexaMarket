package com.example.backend.admin.orderops;

import com.example.backend.admin.orderops.dto.AdminOrderDtos.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Repository
public class AdminOrderOperationsRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public AdminOrderOperationsRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public SummaryResponse summary() {
        String sql = """
            SELECT
              COUNT(*) total_orders,
              SUM(CASE WHEN o.status IN ('PAID','PROCESSING','COMPLETED','REFUNDED') THEN 1 ELSE 0 END) paid_orders,
              SUM(CASE WHEN o.status IN ('PAID','PROCESSING') THEN 1 ELSE 0 END) in_fulfilment,
              SUM(CASE WHEN
                EXISTS (SELECT 1 FROM payments p WHERE p.order_id=o.id AND p.status='FAILED') OR
                EXISTS (SELECT 1 FROM seller_orders so JOIN shipments s ON s.seller_order_id=so.id WHERE so.order_id=o.id AND s.status IN ('FAILED_DELIVERY','RETURNED')) OR
                EXISTS (SELECT 1 FROM refund_requests r WHERE r.order_id=o.id AND r.status IN ('REQUESTED','UNDER_REVIEW','APPROVED','PROCESSING')) OR
                EXISTS (SELECT 1 FROM user_safety_reports ur WHERE ur.related_order_id=o.id AND ur.status IN ('SUBMITTED','UNDER_REVIEW'))
              THEN 1 ELSE 0 END) exception_orders
            FROM orders o
            """;
        return jdbc.queryForObject(sql, Map.of(), (rs, n) -> new SummaryResponse(
                rs.getLong("total_orders"), rs.getLong("paid_orders"), rs.getLong("in_fulfilment"), rs.getLong("exception_orders")
        ));
    }

    public PageResponse<OrderListItem> list(String search, String status, String paymentStatus, String shipmentStatus,
                                            String refundStatus, Long sellerId, Boolean attributed, Boolean exceptionOnly,
                                            LocalDate from, LocalDate to, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        MapSqlParameterSource p = new MapSqlParameterSource();

        if (search != null && !search.isBlank()) {
            where.append(" AND (LOWER(o.order_number) LIKE :search OR LOWER(u.email) LIKE :search OR LOWER(CONCAT(u.first_name,' ',u.last_name)) LIKE :search " +
                    "OR EXISTS (SELECT 1 FROM payments p1 WHERE p1.order_id=o.id AND LOWER(p1.payment_reference) LIKE :search) " +
                    "OR EXISTS (SELECT 1 FROM payment_attempts pa JOIN payments p2 ON p2.id=pa.payment_id WHERE p2.order_id=o.id AND LOWER(COALESCE(pa.provider_reference,'')) LIKE :search) " +
                    "OR EXISTS (SELECT 1 FROM seller_orders sox JOIN seller_profiles spx ON spx.id=sox.seller_id WHERE sox.order_id=o.id AND LOWER(spx.business_name) LIKE :search) " +
                    "OR LOWER(COALESCE(o.agent_code_snapshot,'')) LIKE :search OR LOWER(COALESCE(o.referral_code_snapshot,'')) LIKE :search) ");
            p.addValue("search", "%" + search.trim().toLowerCase(Locale.ROOT) + "%");
        }
        if (status != null && !status.isBlank()) { where.append(" AND o.status=:status "); p.addValue("status", status); }
        if (paymentStatus != null && !paymentStatus.isBlank()) { where.append(" AND EXISTS (SELECT 1 FROM payments p3 WHERE p3.order_id=o.id AND p3.status=:paymentStatus) "); p.addValue("paymentStatus", paymentStatus); }
        if (shipmentStatus != null && !shipmentStatus.isBlank()) { where.append(" AND EXISTS (SELECT 1 FROM seller_orders so3 JOIN shipments sh3 ON sh3.seller_order_id=so3.id WHERE so3.order_id=o.id AND sh3.status=:shipmentStatus) "); p.addValue("shipmentStatus", shipmentStatus); }
        if (refundStatus != null && !refundStatus.isBlank()) { where.append(" AND EXISTS (SELECT 1 FROM refund_requests r3 WHERE r3.order_id=o.id AND r3.status=:refundStatus) "); p.addValue("refundStatus", refundStatus); }
        if (sellerId != null) { where.append(" AND EXISTS (SELECT 1 FROM seller_orders so4 WHERE so4.order_id=o.id AND so4.seller_id=:sellerId) "); p.addValue("sellerId", sellerId); }
        if (attributed != null) { where.append(attributed ? " AND o.referral_click_id IS NOT NULL " : " AND o.referral_click_id IS NULL "); }
        if (Boolean.TRUE.equals(exceptionOnly)) {
            where.append(" AND (EXISTS (SELECT 1 FROM payments ep WHERE ep.order_id=o.id AND ep.status='FAILED') " +
                    "OR EXISTS (SELECT 1 FROM seller_orders eso JOIN shipments es ON es.seller_order_id=eso.id WHERE eso.order_id=o.id AND es.status IN ('FAILED_DELIVERY','RETURNED')) " +
                    "OR EXISTS (SELECT 1 FROM refund_requests er WHERE er.order_id=o.id AND er.status IN ('REQUESTED','UNDER_REVIEW','APPROVED','PROCESSING')) " +
                    "OR EXISTS (SELECT 1 FROM user_safety_reports eur WHERE eur.related_order_id=o.id AND eur.status IN ('SUBMITTED','UNDER_REVIEW'))) ");
        }
        if (from != null) { where.append(" AND o.created_at >= :from "); p.addValue("from", from.atStartOfDay().toInstant(ZoneOffset.UTC)); }
        if (to != null) { where.append(" AND o.created_at < :toExclusive "); p.addValue("toExclusive", to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)); }

        String base = " FROM orders o JOIN users u ON u.id=o.buyer_user_id " + where;
        long total = Optional.ofNullable(jdbc.queryForObject("SELECT COUNT(*) " + base, p, Long.class)).orElse(0L);
        p.addValue("limit", safeSize); p.addValue("offset", safePage * safeSize);

        String sql = """
            SELECT o.id,o.order_number,o.buyer_user_id,CONCAT(u.first_name,' ',u.last_name) buyer_name,u.email buyer_email,
                   o.total_amount,o.status,o.created_at,o.referral_click_id,
                   (SELECT p.status FROM payments p WHERE p.order_id=o.id LIMIT 1) payment_status,
                   (SELECT CASE WHEN COUNT(DISTINCT sh.status)=0 THEN NULL WHEN COUNT(DISTINCT sh.status)=1 THEN MIN(sh.status) ELSE 'MIXED' END
                      FROM seller_orders so JOIN shipments sh ON sh.seller_order_id=so.id WHERE so.order_id=o.id) fulfilment_status,
                   (SELECT CASE WHEN COUNT(DISTINCT rr.status)=0 THEN NULL WHEN COUNT(DISTINCT rr.status)=1 THEN MIN(rr.status) ELSE 'MIXED' END
                      FROM refund_requests rr WHERE rr.order_id=o.id) refund_status,
                   (SELECT COUNT(*) FROM seller_orders sx WHERE sx.order_id=o.id) seller_count,
                   (CASE WHEN EXISTS (SELECT 1 FROM payments ep WHERE ep.order_id=o.id AND ep.status='FAILED') THEN 1 ELSE 0 END +
                    CASE WHEN EXISTS (SELECT 1 FROM seller_orders eso JOIN shipments es ON es.seller_order_id=eso.id WHERE eso.order_id=o.id AND es.status IN ('FAILED_DELIVERY','RETURNED')) THEN 1 ELSE 0 END +
                    CASE WHEN EXISTS (SELECT 1 FROM refund_requests er WHERE er.order_id=o.id AND er.status IN ('REQUESTED','UNDER_REVIEW','APPROVED','PROCESSING')) THEN 1 ELSE 0 END +
                    CASE WHEN EXISTS (SELECT 1 FROM user_safety_reports eur WHERE eur.related_order_id=o.id AND eur.status IN ('SUBMITTED','UNDER_REVIEW')) THEN 1 ELSE 0 END) exception_count
            """ + base + " ORDER BY o.created_at DESC,o.id DESC LIMIT :limit OFFSET :offset";

        List<OrderListItem> rows = jdbc.query(sql, p, (rs, n) -> new OrderListItem(
                rs.getLong("id"), rs.getString("order_number"), rs.getLong("buyer_user_id"), rs.getString("buyer_name"), rs.getString("buyer_email"),
                rs.getBigDecimal("total_amount"), rs.getString("status"), rs.getString("payment_status"), rs.getString("fulfilment_status"),
                rs.getString("refund_status"), rs.getInt("seller_count"), rs.getObject("referral_click_id") != null, rs.getInt("exception_count"), instant(rs, "created_at")
        ));
        int pages = safeSize == 0 ? 0 : (int)Math.ceil((double)total / safeSize);
        return new PageResponse<>(rows, safePage, safeSize, total, pages);
    }

    public Map<String,Object> orderRow(Long id) {
        String sql = """
            SELECT o.*,u.email buyer_email,u.first_name buyer_first_name,u.last_name buyer_last_name,u.status buyer_status,
                   (SELECT COUNT(*) FROM orders ox WHERE ox.buyer_user_id=o.buyer_user_id) buyer_order_count
            FROM orders o JOIN users u ON u.id=o.buyer_user_id WHERE o.id=:id
            """;
        return jdbc.query(sql, Map.of("id", id), rs -> {
            if (!rs.next()) throw new ResourceNotFoundException("Order not found.");
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("id", rs.getLong("id")); m.put("orderNumber", rs.getString("order_number")); m.put("status", rs.getString("status"));
            m.put("subtotal", rs.getBigDecimal("subtotal")); m.put("shippingAmount", rs.getBigDecimal("shipping_amount")); m.put("totalAmount", rs.getBigDecimal("total_amount"));
            m.put("recipientName", rs.getString("recipient_name")); m.put("phoneNumber", rs.getString("phone_number")); m.put("country", rs.getString("country"));
            m.put("city", rs.getString("city")); m.put("area", rs.getString("area")); m.put("addressLine1", rs.getString("address_line_1")); m.put("addressLine2", rs.getString("address_line_2"));
            m.put("deliveryInstructions", rs.getString("delivery_instructions")); m.put("paymentDueAt", instant(rs,"payment_due_at")); m.put("createdAt", instant(rs,"created_at")); m.put("updatedAt", instant(rs,"updated_at"));
            m.put("agentCodeSnapshot", rs.getString("agent_code_snapshot")); m.put("referralCodeSnapshot", rs.getString("referral_code_snapshot")); m.put("attributedProductId", nullableLong(rs,"attributed_product_id"));
            m.put("buyer", new BuyerSummary(rs.getLong("buyer_user_id"), rs.getString("buyer_first_name")+" "+rs.getString("buyer_last_name"), rs.getString("buyer_email"), rs.getString("phone_number"), rs.getString("buyer_status"), rs.getLong("buyer_order_count")));
            return m;
        });
    }

    public List<SellerOrderSummary> sellerOrders(Long orderId) {
        String sql = """
            SELECT so.*,sp.verification_status seller_verification,sp.status seller_status
            FROM seller_orders so JOIN seller_profiles sp ON sp.id=so.seller_id
            WHERE so.order_id=:id ORDER BY so.id
            """;
        return jdbc.query(sql, Map.of("id", orderId), (rs,n) -> {
            long sellerOrderId = rs.getLong("id");
            return new SellerOrderSummary(sellerOrderId, rs.getLong("seller_id"), rs.getString("seller_name"), rs.getString("seller_verification"), rs.getString("seller_status"),
                    rs.getString("fulfillment_type"), rs.getBigDecimal("item_subtotal"), rs.getBigDecimal("shipping_amount"), rs.getBigDecimal("total_amount"), rs.getString("status"),
                    items(sellerOrderId), shipment(sellerOrderId), finance(sellerOrderId));
        });
    }

    private List<OrderItemSummary> items(Long sellerOrderId) {
        String sql = """
            SELECT id,product_id,variant_id,product_name,sku,seller_name,quantity,unit_price,line_subtotal,
                   agent_commission_snapshot,platform_fee_snapshot,seller_amount_snapshot,attributed
            FROM order_items WHERE seller_order_id=:id ORDER BY id
            """;
        return jdbc.query(sql, Map.of("id", sellerOrderId), (rs,n) -> new OrderItemSummary(
                rs.getLong("id"), rs.getLong("product_id"), rs.getLong("variant_id"), rs.getString("product_name"), rs.getString("sku"), rs.getString("seller_name"),
                rs.getInt("quantity"), rs.getBigDecimal("unit_price"), rs.getBigDecimal("line_subtotal"), rs.getBigDecimal("agent_commission_snapshot"),
                rs.getBigDecimal("platform_fee_snapshot"), rs.getBigDecimal("seller_amount_snapshot"), rs.getBoolean("attributed")
        ));
    }

    private ShipmentSummary shipment(Long sellerOrderId) {
        String sql = "SELECT * FROM shipments WHERE seller_order_id=:id";
        List<ShipmentSummary> rows = jdbc.query(sql, Map.of("id", sellerOrderId), (rs,n) -> {
            long id=rs.getLong("id");
            List<ShipmentEventSummary> events=jdbc.query("SELECT * FROM shipment_events WHERE shipment_id=:id ORDER BY occurred_at,id",Map.of("id",id),(er,en)->new ShipmentEventSummary(er.getLong("id"),er.getString("status"),er.getString("event_type"),er.getString("note"),instant(er,"occurred_at")));
            return new ShipmentSummary(id,rs.getString("status"),rs.getString("fulfillment_type"),rs.getString("shipping_zone_code"),rs.getString("shipping_zone_name"),rs.getBigDecimal("shipping_amount"),instant(rs,"created_at"),instant(rs,"updated_at"),events);
        });
        return rows.isEmpty()?null:rows.getFirst();
    }

    private FinancialSummary finance(Long sellerOrderId) {
        List<FinancialSummary> rows=jdbc.query("SELECT * FROM financial_snapshots WHERE seller_order_id=:id",Map.of("id",sellerOrderId),(rs,n)->new FinancialSummary(
                rs.getLong("id"),rs.getBigDecimal("product_subtotal"),rs.getBigDecimal("shipping_fee"),rs.getBigDecimal("buyer_total"),rs.getBigDecimal("agent_commission"),rs.getBigDecimal("platform_fee"),rs.getBigDecimal("seller_product_amount"),rs.getBigDecimal("processing_fee"),rs.getBigDecimal("refund_amount"),rs.getBigDecimal("net_collected"),rs.getString("collection_status"),rs.getString("settlement_status"),instant(rs,"paid_at"),instant(rs,"delivered_at"),instant(rs,"eligible_at"),instant(rs,"settled_at")));
        return rows.isEmpty()?null:rows.getFirst();
    }

    public PaymentSummary payment(Long orderId) {
        List<PaymentSummary> rows=jdbc.query("SELECT * FROM payments WHERE order_id=:id",Map.of("id",orderId),(rs,n)->{
            long id=rs.getLong("id");
            List<PaymentAttemptSummary> attempts=jdbc.query("SELECT * FROM payment_attempts WHERE payment_id=:id ORDER BY attempt_number",Map.of("id",id),(ar,an)->new PaymentAttemptSummary(ar.getLong("id"),ar.getInt("attempt_number"),ar.getString("provider"),ar.getString("method"),ar.getString("status"),ar.getString("provider_reference"),ar.getString("failure_code"),ar.getString("failure_message"),instant(ar,"initiated_at"),instant(ar,"completed_at")));
            return new PaymentSummary(id,rs.getString("payment_reference"),rs.getString("method"),rs.getString("provider"),rs.getString("status"),rs.getBigDecimal("amount"),rs.getString("currency"),instant(rs,"paid_at"),instant(rs,"created_at"),attempts);
        });
        return rows.isEmpty()?null:rows.getFirst();
    }

    public List<RefundSummary> refunds(Long orderId) {
        return jdbc.query("SELECT * FROM refund_requests WHERE order_id=:id ORDER BY requested_at,id",Map.of("id",orderId),(rs,n)->new RefundSummary(rs.getLong("id"),rs.getString("request_number"),rs.getString("status"),rs.getString("reason_code"),rs.getString("reason_details"),rs.getBigDecimal("requested_amount"),rs.getBigDecimal("approved_amount"),rs.getString("currency"),instant(rs,"requested_at"),instant(rs,"completed_at")));
    }

    public List<CommissionSummary> commissions(Long orderId) {
        String sql="""
            SELECT ac.*,ap.display_name agent_name FROM agent_commissions ac JOIN agent_profiles ap ON ap.id=ac.agent_id
            WHERE ac.marketplace_order_id=:id ORDER BY ac.created_at,ac.id
            """;
        return jdbc.query(sql,Map.of("id",orderId),(rs,n)->new CommissionSummary(rs.getLong("id"),rs.getLong("agent_id"),rs.getString("agent_code_snapshot"),rs.getString("agent_name"),rs.getLong("seller_order_id"),rs.getBigDecimal("amount"),rs.getString("currency"),rs.getString("status"),instant(rs,"created_at")));
    }

    public List<RiskCaseSummary> riskCases(Long orderId) {
        String sql="""
            SELECT DISTINCT rc.id,rc.case_number,rc.status,rc.severity,rc.primary_domain,rc.summary,rc.created_at
            FROM risk_cases rc
            LEFT JOIN risk_case_links l ON l.risk_case_id=rc.id
            LEFT JOIN user_safety_reports r ON r.risk_case_id=rc.id
            WHERE (l.entity_type='ORDER' AND CAST(l.entity_id AS UNSIGNED)=:id) OR r.related_order_id=:id
            ORDER BY rc.created_at DESC
            """;
        return jdbc.query(sql,Map.of("id",orderId),(rs,n)->new RiskCaseSummary(rs.getLong("id"),rs.getString("case_number"),rs.getString("status"),rs.getString("severity"),rs.getString("primary_domain"),rs.getString("summary")));
    }

    public List<SupportNoteResponse> notes(Long orderId) {
        String sql="""
            SELECT n.*,u.first_name,u.last_name,u.email FROM admin_order_support_notes n JOIN users u ON u.id=n.admin_user_id
            WHERE n.order_id=:id ORDER BY n.created_at DESC,n.id DESC
            """;
        return jdbc.query(sql,Map.of("id",orderId),(rs,n)->note(rs));
    }

    public SupportNoteResponse addNote(Long orderId, Long adminUserId, String note) {
        if (!exists(orderId)) throw new ResourceNotFoundException("Order not found.");
        MapSqlParameterSource p=new MapSqlParameterSource().addValue("orderId",orderId).addValue("adminId",adminUserId).addValue("note",note.trim());
        jdbc.update("INSERT INTO admin_order_support_notes(order_id,admin_user_id,note) VALUES(:orderId,:adminId,:note)",p);
        Long id=jdbc.queryForObject("SELECT LAST_INSERT_ID()",Map.of(),Long.class);
        return jdbc.queryForObject("SELECT n.*,u.first_name,u.last_name,u.email FROM admin_order_support_notes n JOIN users u ON u.id=n.admin_user_id WHERE n.id=:id",Map.of("id",id),(rs,n)->note(rs));
    }

    public boolean exists(Long orderId){ return Optional.ofNullable(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE id=:id",Map.of("id",orderId),Long.class)).orElse(0L)>0; }

    public List<TimelineEvent> timeline(Long orderId) {
        String sql="""
            SELECT occurred_at,type,title,description,severity,entity_type,entity_id,action_url FROM (
              SELECT o.created_at occurred_at,'ORDER' type,'Order created' title,CONCAT('Order ',o.order_number,' was created.') description,'INFO' severity,'ORDER' entity_type,CAST(o.id AS CHAR) entity_id,NULL action_url FROM orders o WHERE o.id=:id
              UNION ALL
              SELECT pa.initiated_at,'PAYMENT','Payment attempt',CONCAT(pa.provider,' ',pa.status,COALESCE(CONCAT(' · ',pa.provider_reference),'')),CASE WHEN pa.status='FAILED' THEN 'ERROR' ELSE 'INFO' END,'PAYMENT_ATTEMPT',CAST(pa.id AS CHAR),'/admin/payments' FROM payment_attempts pa JOIN payments p ON p.id=pa.payment_id WHERE p.order_id=:id
              UNION ALL
              SELECT p.paid_at,'PAYMENT','Payment confirmed',CONCAT(p.currency,' ',FORMAT(p.amount,2),' confirmed.'),'SUCCESS','PAYMENT',CAST(p.id AS CHAR),'/admin/payments' FROM payments p WHERE p.order_id=:id AND p.paid_at IS NOT NULL
              UNION ALL
              SELECT se.occurred_at,'SHIPMENT',REPLACE(se.event_type,'_',' '),COALESCE(se.note,CONCAT('Shipment status ',se.status)),CASE WHEN se.status IN ('FAILED_DELIVERY','RETURNED') THEN 'ERROR' WHEN se.status='DELIVERED' THEN 'SUCCESS' ELSE 'INFO' END,'SHIPMENT',CAST(s.id AS CHAR),'/admin/shipping' FROM shipment_events se JOIN shipments s ON s.id=se.shipment_id JOIN seller_orders so ON so.id=s.seller_order_id WHERE so.order_id=:id
              UNION ALL
              SELECT re.occurred_at,'REFUND',REPLACE(re.event_type,'_',' '),COALESCE(re.note,'Refund event'),CASE WHEN re.event_type LIKE '%REJECT%' THEN 'WARNING' WHEN re.event_type LIKE '%COMPLETE%' THEN 'SUCCESS' ELSE 'INFO' END,'REFUND_REQUEST',CAST(rr.id AS CHAR),CONCAT('/admin/refunds/',rr.id) FROM refund_events re JOIN refund_requests rr ON rr.id=re.refund_request_id WHERE rr.order_id=:id
              UNION ALL
              SELECT fe.occurred_at,'FINANCE',REPLACE(fe.event_type,'_',' '),COALESCE(fe.note,'Financial event'),'INFO','FINANCIAL_SNAPSHOT',CAST(fs.id AS CHAR),'/admin/finance' FROM financial_events fe JOIN financial_snapshots fs ON fs.id=fe.financial_snapshot_id JOIN seller_orders so ON so.id=fs.seller_order_id WHERE so.order_id=:id
              UNION ALL
              SELECT n.created_at,'SUPPORT','Internal support note',n.note COLLATE utf8mb4_0900_ai_ci,'INFO','ORDER_SUPPORT_NOTE',CAST(n.id AS CHAR),NULL FROM admin_order_support_notes n WHERE n.order_id=:id
            ) x ORDER BY occurred_at,type,title
            """;
        return jdbc.query(sql,Map.of("id",orderId),(rs,n)->new TimelineEvent(instant(rs,"occurred_at"),rs.getString("type"),titleCase(rs.getString("title")),rs.getString("description"),rs.getString("severity"),rs.getString("entity_type"),rs.getString("entity_id"),rs.getString("action_url")));
    }

    private SupportNoteResponse note(ResultSet rs) throws SQLException { return new SupportNoteResponse(rs.getLong("id"),rs.getLong("order_id"),rs.getLong("admin_user_id"),rs.getString("first_name")+" "+rs.getString("last_name"),rs.getString("email"),rs.getString("note"),instant(rs,"created_at")); }
    private static Instant instant(ResultSet rs,String col) throws SQLException { Timestamp ts=rs.getTimestamp(col); return ts==null?null:ts.toInstant(); }
    private static Long nullableLong(ResultSet rs,String col) throws SQLException { long v=rs.getLong(col); return rs.wasNull()?null:v; }
    private static String titleCase(String value){ if(value==null)return null; String s=value.toLowerCase(Locale.ROOT); StringBuilder out=new StringBuilder(); boolean cap=true; for(char c:s.toCharArray()){ if(c==' '){out.append(c);cap=true;} else if(cap){out.append(Character.toUpperCase(c));cap=false;} else out.append(c);} return out.toString(); }
}
