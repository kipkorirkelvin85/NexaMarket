package com.example.backend.finance.engine;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.dto.*;
import com.example.backend.order.SellerOrder;
import com.example.backend.order.SellerOrderRepository;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class FinancialEngineService {
 private final FinancialSnapshotRepository snapshots;
 private final FinancialEventRepository events;
 private final SellerOrderRepository sellerOrders;
 private final SellerProfileRepository sellers;

 public FinancialEngineService(FinancialSnapshotRepository snapshots,FinancialEventRepository events,SellerOrderRepository sellerOrders,SellerProfileRepository sellers){
  this.snapshots=snapshots;this.events=events;this.sellerOrders=sellerOrders;this.sellers=sellers;
 }

 @Transactional
 public FinancialSnapshot createInitialSnapshot(SellerOrder so){
  return snapshots.findBySellerOrderId(so.getId()).orElseGet(()->{
   FinancialSnapshot s=new FinancialSnapshot();
   s.setSellerOrder(so);
   s.setProductSubtotal(nn(so.getItemSubtotal()));
   s.setShippingFee(nn(so.getShippingAmount()));
   s.setBuyerTotal(nn(so.getTotalAmount()));
   s.setAgentCommission(nn(so.getAgentCommissionAmount()));
   s.setPlatformFee(nn(so.getPlatformFeeAmount()));
   s.setSellerProductAmount(nn(so.getSellerProductAmount()));
   s.setProcessingFee(BigDecimal.ZERO);
   s.setRefundAmount(BigDecimal.ZERO);
   s.setNetCollected(BigDecimal.ZERO);
   s.setCollectionStatus(CollectionStatus.UNPAID);
   s.setSettlementStatus(SettlementStatus.NOT_ELIGIBLE);
   FinancialSnapshot saved=snapshots.saveAndFlush(s);
   addEvent(saved,"SNAPSHOT_CREATED","Financial snapshot created from SellerOrder commercial values.");
   return saved;
  });
 }

 @Transactional
 public void markDelivered(Long sellerOrderId){
  FinancialSnapshot s=snapshot(sellerOrderId);
  if(s.getDeliveredAt()!=null)return;
  s.setDeliveredAt(Instant.now());
  if(s.getCollectionStatus()==CollectionStatus.PAID){
   s.setSettlementStatus(SettlementStatus.ELIGIBLE);
   s.setEligibleAt(Instant.now());
   addEvent(s,"SETTLEMENT_ELIGIBLE","Shipment delivered and payment already confirmed.");
  }else{
   s.setSettlementStatus(SettlementStatus.AWAITING_PAYMENT);
   addEvent(s,"DELIVERY_CONFIRMED","Shipment delivered; settlement remains blocked until payment is confirmed.");
  }
 }

 @Transactional
 public void cancelUnpaid(Long sellerOrderId,String reason){
  FinancialSnapshot s=snapshots.findBySellerOrderId(sellerOrderId).orElse(null);
  if(s==null)return;
  if(s.getCollectionStatus()==CollectionStatus.UNPAID){
   s.setSettlementStatus(SettlementStatus.CANCELLED);
   addEvent(s,"ORDER_CANCELLED",reason);
  }
 }

 @Transactional
 public void recordPaymentConfirmed(Long sellerOrderId,BigDecimal collectedAmount,BigDecimal processingFee){
  FinancialSnapshot s=snapshot(sellerOrderId);
  if(s.getCollectionStatus()==CollectionStatus.PAID)return;
  s.setNetCollected(nn(collectedAmount));
  s.setProcessingFee(nn(processingFee));
  s.setCollectionStatus(CollectionStatus.PAID);
  s.setPaidAt(Instant.now());
  if(s.getDeliveredAt()!=null){
   s.setSettlementStatus(SettlementStatus.ELIGIBLE);
   s.setEligibleAt(Instant.now());
   addEvent(s,"SETTLEMENT_ELIGIBLE","Payment confirmed after delivery; funds are eligible.");
  }else{
   s.setSettlementStatus(SettlementStatus.NOT_ELIGIBLE);
   addEvent(s,"PAYMENT_CONFIRMED","Payment confirmed; settlement remains blocked until delivery.");
  }
 }

 @Transactional(readOnly=true)
 public FinancialSnapshotResponse sellerSnapshot(Jwt jwt,Long sellerOrderId){
  SellerProfile seller=currentVerifiedSeller(jwt);
  SellerOrder so=sellerOrders.findByIdAndSellerId(sellerOrderId,seller.getId()).orElseThrow(()->new ResourceNotFoundException("Seller order not found."));
  return response(snapshot(so.getId()));
 }

 @Transactional(readOnly=true)
 public List<FinancialSnapshotResponse> adminSnapshots(){return snapshots.findAllByOrderByCreatedAtDesc().stream().map(this::response).toList();}

 @Transactional(readOnly=true)
 public FinancialSnapshotResponse adminSnapshot(Long sellerOrderId){return response(snapshot(sellerOrderId));}

 private FinancialSnapshot snapshot(Long sellerOrderId){
  return snapshots.findBySellerOrderId(sellerOrderId).orElseThrow(()->new ResourceNotFoundException("Financial snapshot not found."));
 }

 private void addEvent(FinancialSnapshot s,String type,String note){
  FinancialEvent e=new FinancialEvent();e.setFinancialSnapshot(s);e.setEventType(type);e.setNote(note);e.setOccurredAt(Instant.now());events.save(e);
 }

 private FinancialSnapshotResponse response(FinancialSnapshot s){
  SellerOrder so=s.getSellerOrder();
  var ev=events.findByFinancialSnapshotIdOrderByOccurredAtAscIdAsc(s.getId()).stream()
   .map(e->new FinancialEventResponse(e.getId(),e.getEventType(),e.getNote(),e.getOccurredAt())).toList();
  return new FinancialSnapshotResponse(
   s.getId(),so.getId(),so.getOrder().getId(),so.getOrder().getOrderNumber(),so.getSellerName(),
   s.getProductSubtotal(),s.getShippingFee(),s.getBuyerTotal(),s.getAgentCommission(),s.getPlatformFee(),s.getSellerProductAmount(),
   s.getProcessingFee(),s.getRefundAmount(),s.getNetCollected(),s.getCollectionStatus(),s.getSettlementStatus(),
   s.getDeliveredAt(),s.getPaidAt(),s.getEligibleAt(),s.getSettledAt(),ev,s.getCreatedAt(),s.getUpdatedAt()
  );
 }

 private SellerProfile currentVerifiedSeller(Jwt jwt){
  SellerProfile s=sellers.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Seller profile not found."));
  if(s.getVerificationStatus()!=VerificationStatus.VERIFIED||s.getStatus()!=ProfileStatus.ACTIVE)throw new IllegalStateException("Seller account must be active and verified.");
  return s;
 }

 private BigDecimal nn(BigDecimal value){return value==null?BigDecimal.ZERO:value;}
}
