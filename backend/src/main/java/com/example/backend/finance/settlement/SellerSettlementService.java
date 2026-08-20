package com.example.backend.finance.settlement;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.finance.engine.FinancialSnapshotRepository;
import com.example.backend.finance.engine.SettlementStatus;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.*;
import com.example.backend.notification.*;
import com.example.backend.trustsafety.RiskDetectionService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class SellerSettlementService {
    private final SellerSettlementRepository settlements; private final SellerSettlementEventRepository events;
    private final FinancialSnapshotRepository snapshots; private final SellerProfileRepository sellers;
    private final NotificationService notifications;
    private final RiskDetectionService riskDetection;
    public SellerSettlementService(SellerSettlementRepository settlements,SellerSettlementEventRepository events,FinancialSnapshotRepository snapshots,SellerProfileRepository sellers,NotificationService notifications,RiskDetectionService riskDetection){this.settlements=settlements;this.events=events;this.snapshots=snapshots;this.sellers=sellers;this.notifications=notifications;this.riskDetection=riskDetection;}

    @Transactional
    public SellerSettlement create(Long sellerOrderId,String destinationType,String destinationReference){
        FinancialSnapshot s=snapshots.findBySellerOrderId(sellerOrderId).orElseThrow(()->new ResourceNotFoundException("Financial snapshot not found."));
        if(s.getSettlementStatus()!=SettlementStatus.ELIGIBLE)throw new IllegalStateException("Seller order is not eligible for settlement.");
        if(settlements.existsBySellerOrderIdAndStatusIn(sellerOrderId,List.of(SellerSettlementStatus.REQUESTED,SellerSettlementStatus.PROCESSING,SellerSettlementStatus.PAID)))throw new IllegalStateException("An active or completed settlement already exists for this seller order.");
        if(destinationType==null||destinationType.isBlank()||destinationReference==null||destinationReference.isBlank())throw new IllegalArgumentException("Settlement destination is required.");
        BigDecimal amount=s.getSellerProductAmount().add(s.getShippingFee()).subtract(s.getProcessingFee());
        if(amount.signum()<=0)throw new IllegalStateException("Settlement amount must be positive.");
        SellerSettlement x=new SellerSettlement();x.setFinancialSnapshot(s);x.setSellerOrder(s.getSellerOrder());x.setSeller(s.getSellerOrder().getSeller());x.setAmount(amount);x.setCurrency("KES");x.setDestinationType(destinationType.trim());x.setDestinationReference(destinationReference.trim());x.setStatus(SellerSettlementStatus.REQUESTED);x.setRequestedAt(Instant.now());SellerSettlement saved=settlements.saveAndFlush(x);addEvent(saved,"SETTLEMENT_REQUESTED","Settlement created for eligible seller proceeds.");notifySeller(saved,NotificationSeverity.WARNING,"Settlement requested","Your KES " + amount.toPlainString() + " settlement was created.");return saved;
    }
    @Transactional public SellerSettlement markProcessing(Long id){SellerSettlement x=get(id);require(x,SellerSettlementStatus.REQUESTED,SellerSettlementStatus.FAILED);x.setStatus(SellerSettlementStatus.PROCESSING);x.setProcessingAt(Instant.now());addEvent(x,"SETTLEMENT_PROCESSING","Settlement processing started.");notifySeller(x,NotificationSeverity.WARNING,"Settlement processing","Your settlement is being processed.");return x;}
    @Transactional public SellerSettlement markFailed(Long id,String code,String message){SellerSettlement x=get(id);if(x.getStatus()==SellerSettlementStatus.PAID)throw new IllegalStateException("Paid settlement cannot fail.");x.setStatus(SellerSettlementStatus.FAILED);x.setFailureCode(code);x.setFailureMessage(message);x.setFailedAt(Instant.now());addEvent(x,"SETTLEMENT_FAILED",message);notifySeller(x,NotificationSeverity.ERROR,"Settlement failed","Your settlement could not be completed.");notifications.notifyActiveAdmins(NotificationType.SETTLEMENT,NotificationSeverity.ERROR,"Seller settlement failed","Settlement #"+x.getId()+" requires attention.","SELLER_SETTLEMENT",x.getId().toString(),"/admin/finance",null,"settlement:"+x.getId()+":FAILED");riskDetection.settlementFailed(x);return x;}
    @Transactional public SellerSettlement markPaid(Long id,String provider,String providerReference){SellerSettlement x=get(id);require(x,SellerSettlementStatus.REQUESTED,SellerSettlementStatus.PROCESSING);x.setStatus(SellerSettlementStatus.PAID);x.setProvider(provider);x.setProviderReference(providerReference);x.setPaidAt(Instant.now());FinancialSnapshot s=x.getFinancialSnapshot();s.setSettlementStatus(SettlementStatus.SETTLED);s.setSettledAt(Instant.now());addEvent(x,"SETTLEMENT_PAID","Seller settlement completed.");notifySeller(x,NotificationSeverity.SUCCESS,"Settlement paid","Your KES "+x.getAmount().toPlainString()+" settlement has been paid.");return x;}
    @Transactional(readOnly=true) public List<SellerSettlement> sellerHistory(Jwt jwt){SellerProfile s=currentSeller(jwt);return settlements.findBySellerIdOrderByCreatedAtDesc(s.getId());}
    @Transactional(readOnly=true) public List<SellerSettlement> adminAll(){return settlements.findAllByOrderByCreatedAtDesc();}
    @Transactional(readOnly=true) public SellerSettlement adminGet(Long id){return get(id);}
    private SellerSettlement get(Long id){return settlements.findById(id).orElseThrow(()->new ResourceNotFoundException("Seller settlement not found."));}
    private SellerProfile currentSeller(Jwt jwt){SellerProfile s=sellers.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Seller profile not found."));if(s.getVerificationStatus()!=VerificationStatus.VERIFIED||s.getStatus()!=ProfileStatus.ACTIVE)throw new IllegalStateException("Seller account must be active and verified.");return s;}
    private void addEvent(SellerSettlement x,String type,String note){SellerSettlementEvent e=new SellerSettlementEvent();e.setSettlement(x);e.setEventType(type);e.setNote(note);e.setOccurredAt(Instant.now());events.save(e);}
    private void notifySeller(SellerSettlement x,NotificationSeverity severity,String title,String message){notifications.notifyUser(x.getSeller().getUser().getId(),NotificationType.SETTLEMENT,severity,title,message,"SELLER_SETTLEMENT",x.getId().toString(),"/seller/finance",null,"settlement:"+x.getId()+":"+x.getStatus()+":seller");}
    private void require(SellerSettlement x,SellerSettlementStatus...allowed){for(var s:allowed)if(x.getStatus()==s)return;throw new IllegalStateException("Invalid settlement state transition from "+x.getStatus()+".");}
}
