package com.example.backend.admin.orderops;

import com.example.backend.admin.orderops.dto.AdminOrderDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class AdminOrderOperationsService {
    private final AdminOrderOperationsRepository repository;
    public AdminOrderOperationsService(AdminOrderOperationsRepository repository){this.repository=repository;}

    @Transactional(readOnly=true)
    public SummaryResponse summary(){return repository.summary();}

    @Transactional(readOnly=true)
    public PageResponse<OrderListItem> list(String search,String status,String paymentStatus,String shipmentStatus,String refundStatus,Long sellerId,Boolean attributed,Boolean exceptionOnly,LocalDate from,LocalDate to,int page,int size){
        return repository.list(search,status,paymentStatus,shipmentStatus,refundStatus,sellerId,attributed,exceptionOnly,from,to,page,size);
    }

    @Transactional(readOnly=true)
    public OrderDetailResponse get(Long id){
        Map<String,Object> row=repository.orderRow(id);
        List<SellerOrderSummary> sellerOrders=repository.sellerOrders(id);
        PaymentSummary payment=repository.payment(id);
        List<RefundSummary> refunds=repository.refunds(id);
        List<CommissionSummary> commissions=repository.commissions(id);
        List<RiskCaseSummary> riskCases=repository.riskCases(id);
        List<SupportNoteResponse> notes=repository.notes(id);
        List<TimelineEvent> timeline=repository.timeline(id);
        List<String> exceptions=new ArrayList<>();
        if(payment!=null&&"FAILED".equals(payment.status()))exceptions.add("Payment has a failed terminal state and may require reconciliation or Buyer support.");
        if(sellerOrders.stream().anyMatch(s->s.shipment()!=null&&Set.of("FAILED_DELIVERY","RETURNED").contains(s.shipment().status())))exceptions.add("One or more shipments have a delivery exception.");
        if(refunds.stream().anyMatch(r->Set.of("REQUESTED","UNDER_REVIEW","APPROVED","PROCESSING").contains(r.status())))exceptions.add("A refund requires or is undergoing operational attention.");
        if(riskCases.stream().anyMatch(r->Set.of("OPEN","UNDER_REVIEW","ESCALATED").contains(r.status())))exceptions.add("This order is linked to an active Trust & Safety case.");
        boolean paid=payment!=null&&Set.of("PAID","PARTIALLY_REFUNDED","REFUNDED").contains(payment.status());
        if(paid&&sellerOrders.stream().allMatch(s->s.shipment()==null||"PENDING".equals(s.shipment().status())))exceptions.add("Paid order has not progressed beyond initial shipment state.");
        return new OrderDetailResponse(
                (Long)row.get("id"),(String)row.get("orderNumber"),(String)row.get("status"),(java.math.BigDecimal)row.get("subtotal"),(java.math.BigDecimal)row.get("shippingAmount"),(java.math.BigDecimal)row.get("totalAmount"),
                (String)row.get("recipientName"),(String)row.get("phoneNumber"),(String)row.get("country"),(String)row.get("city"),(String)row.get("area"),(String)row.get("addressLine1"),(String)row.get("addressLine2"),(String)row.get("deliveryInstructions"),
                (java.time.Instant)row.get("paymentDueAt"),(java.time.Instant)row.get("createdAt"),(java.time.Instant)row.get("updatedAt"),(BuyerSummary)row.get("buyer"),sellerOrders,payment,refunds,commissions,riskCases,notes,timeline,exceptions,
                (String)row.get("agentCodeSnapshot"),(String)row.get("referralCodeSnapshot"),(Long)row.get("attributedProductId")
        );
    }

    @Transactional
    public SupportNoteResponse addNote(Long orderId,Long adminUserId,String note){return repository.addNote(orderId,adminUserId,note);}
}
