package com.example.backend.checkout;

import com.example.backend.address.*;
import com.example.backend.cart.*;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.catalog.inventory.*;
import com.example.backend.catalog.product.*;
import com.example.backend.checkout.dto.*;
import com.example.backend.user.CommercialRestrictionService;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.referral.*;
import com.example.backend.agent.promotion.AgentPromotionStatus;
import com.example.backend.agent.referral.ReferralLinkStatus;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.user.*; import com.example.backend.settings.MarketplaceSettingsService;
import com.example.backend.shipping.ShippingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class CheckoutService {
    private final CheckoutSessionRepository sessions; private final CommercialRestrictionService commercialRestrictions; private final CheckoutItemRepository checkoutItems;
    private final CartRepository carts; private final CartItemRepository cartItems; private final ProductVariantRepository variants;
    private final InventoryItemRepository inventory; private final InventoryService inventoryService; private final BuyerAddressRepository addresses;
    private final ReferralClickRepository referralClicks; private final PublicReferralService publicReferralService; private final UserRepository users; private final ShippingService shippingService;
    private final int reservationMinutes; private final MarketplaceSettingsService marketplaceSettings;

    public CheckoutService(CheckoutSessionRepository sessions,CheckoutItemRepository checkoutItems,CartRepository carts,CartItemRepository cartItems,
                           ProductVariantRepository variants,InventoryItemRepository inventory,InventoryService inventoryService,BuyerAddressRepository addresses,
                           ReferralClickRepository referralClicks,PublicReferralService publicReferralService,UserRepository users,ShippingService shippingService,
                           @Value("${app.checkout.reservation-minutes:15}") int reservationMinutes, MarketplaceSettingsService marketplaceSettings, CommercialRestrictionService commercialRestrictions){
        this.sessions=sessions;this.checkoutItems=checkoutItems;this.carts=carts;this.cartItems=cartItems;this.variants=variants;this.inventory=inventory;
        this.inventoryService=inventoryService;this.addresses=addresses;this.referralClicks=referralClicks;this.publicReferralService=publicReferralService;this.users=users;this.shippingService=shippingService;this.reservationMinutes=reservationMinutes;this.marketplaceSettings=marketplaceSettings;this.commercialRestrictions=commercialRestrictions;
    }

    @Transactional
    public CheckoutSessionResponse create(Jwt jwt,CreateCheckoutRequest request){commercialRestrictions.requireCommercialActivityAllowed(jwt);
        marketplaceSettings.requireOrderingAllowed();
        User buyer=currentBuyer(jwt); String key=request.idempotencyKey().trim();
        Optional<CheckoutSession> existing=sessions.findByBuyerIdAndIdempotencyKey(buyer.getId(),key);
        if(existing.isPresent()) return response(existing.get());
        for(CheckoutSession prior:sessions.findByBuyerIdAndStatus(buyer.getId(),CheckoutStatus.READY)) cancelInternal(prior,CheckoutStatus.CANCELLED);
        Cart cart=carts.findByBuyerId(buyer.getId()).orElseThrow(()->new IllegalStateException("Your cart is empty."));
        List<CartItem> rows=cartItems.findByCartIdOrderByIdAsc(cart.getId()); if(rows.isEmpty()) throw new IllegalStateException("Your cart is empty.");
        BigDecimal subtotal=BigDecimal.ZERO;
        for(CartItem row:rows){
            ProductVariant v=variants.findById(row.getVariant().getId()).orElseThrow(()->new ResourceNotFoundException("Product variant not found."));
            Product p=v.getProduct();
            if(!v.isActive()||p.getStatus()!=ProductStatus.ACTIVE) throw new IllegalStateException(p.getName()+" is no longer available.");
            if(p.getFulfillmentType()==FulfillmentType.LEAD_CONTACT_SELLER) throw new IllegalStateException(p.getName()+" must be purchased by contacting the seller.");
            InventoryItem stock=inventory.findByVariantIdForUpdate(v.getId()).orElseThrow(()->new ResourceNotFoundException("Inventory not found."));
            if(stock.availableQuantity()<row.getQuantity()) throw new IllegalStateException("Insufficient stock for "+p.getName()+".");
            BigDecimal unit=v.getPriceOverride()==null?p.getPrice():v.getPriceOverride(); subtotal=subtotal.add(unit.multiply(BigDecimal.valueOf(row.getQuantity())));
        }
        boolean deliveryRequired=shippingService.requiresDelivery(rows); BuyerAddress address=null;
        if(deliveryRequired){if(request.addressId()==null) throw new IllegalArgumentException("A delivery address is required for this cart.");address=addresses.findByIdAndBuyerIdAndActiveTrue(request.addressId(),buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Delivery address not found."));}
        else if(request.addressId()!=null){address=addresses.findByIdAndBuyerIdAndActiveTrue(request.addressId(),buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Delivery address not found."));}
        ShippingService.Quote shippingQuote=shippingService.quote(address,rows);
        ReferralClick attribution=resolveAttribution(request.attributionToken(),request.referralCode(),rows);
        BigDecimal shipping=shippingQuote.totalShipping();
        CheckoutSession s=new CheckoutSession(); s.setBuyer(buyer); s.setAddress(address); s.setIdempotencyKey(key); s.setSubtotal(subtotal); s.setShippingAmount(shipping); s.setTotalAmount(subtotal.add(shipping)); s.setExpiresAt(Instant.now().plus(reservationMinutes,ChronoUnit.MINUTES));
        if(address!=null){s.setRecipientName(address.getRecipientName());s.setPhoneNumber(address.getPhoneNumber());s.setCountry(address.getCountry());s.setCity(address.getCity());s.setArea(address.getArea());s.setAddressLine1(address.getAddressLine1());s.setAddressLine2(address.getAddressLine2());s.setDeliveryInstructions(address.getDeliveryInstructions());}
        if(attribution!=null){s.setReferralClick(attribution);s.setAttributedProduct(attribution.getReferralLink().getPromotion().getProduct());}
        sessions.saveAndFlush(s); shippingService.persistGroups(s,shippingQuote);
        for(CartItem row:rows){ProductVariant v=row.getVariant();Product p=v.getProduct();BigDecimal unit=v.getPriceOverride()==null?p.getPrice():v.getPriceOverride();CheckoutItem ci=new CheckoutItem();ci.setCheckoutSession(s);ci.setProduct(p);ci.setVariant(v);ci.setSeller(p.getSeller());ci.setProductName(p.getName());ci.setSku(v.getSku());ci.setFulfillmentType(p.getFulfillmentType());ci.setQuantity(row.getQuantity());ci.setUnitPrice(unit);ci.setLineSubtotal(unit.multiply(BigDecimal.valueOf(row.getQuantity())));checkoutItems.save(ci);inventoryService.reserve(v.getId(),row.getQuantity(),"CHECKOUT-"+s.getId());}
        return response(s);
    }
    @Transactional(readOnly=true) public CheckoutSessionResponse get(Jwt jwt,Long id){User buyer=currentBuyer(jwt);CheckoutSession s=sessions.findByIdAndBuyerId(id,buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Checkout session not found."));return response(s);}
    @Transactional public CheckoutSessionResponse cancel(Jwt jwt,Long id){User buyer=currentBuyer(jwt);CheckoutSession s=sessions.findByIdAndBuyerId(id,buyer.getId()).orElseThrow(()->new ResourceNotFoundException("Checkout session not found."));if(s.getStatus()==CheckoutStatus.READY)cancelInternal(s,CheckoutStatus.CANCELLED);return response(s);}
    @Scheduled(fixedDelayString="${app.checkout.expiry-scan-ms:60000}") @Transactional public void expireReservations(){for(CheckoutSession s:sessions.findByStatusAndExpiresAtBefore(CheckoutStatus.READY,Instant.now())) cancelInternal(s,CheckoutStatus.EXPIRED);}
    private void cancelInternal(CheckoutSession s,CheckoutStatus status){if(s.getStatus()!=CheckoutStatus.READY)return;s.setStatus(status);for(CheckoutItem item:checkoutItems.findByCheckoutSessionIdOrderByIdAsc(s.getId())) inventoryService.releaseReservation(item.getVariant().getId(),item.getQuantity(),"CHECKOUT-"+s.getId());}
    private ReferralClick resolveAttribution(String rawToken,String manualReferralCode,List<CartItem> rows){
        String token=rawToken;
        if((token==null||token.isBlank())&&manualReferralCode!=null&&!manualReferralCode.isBlank()){var manualClick=publicReferralService.registerClick(manualReferralCode.trim());token=manualClick.attributionToken();}
        if(token==null||token.isBlank())return null;
        ReferralClick click=referralClicks.findByAttributionTokenHash(sha256(token.trim())).orElseThrow(()->new IllegalArgumentException("Referral attribution token is invalid."));
        if(click.getExpiresAt().isBefore(Instant.now()))throw new IllegalArgumentException("Referral attribution token has expired.");
        var link=click.getReferralLink();var promotion=link.getPromotion();var agent=promotion.getAgent();var product=promotion.getProduct();
        if(link.getStatus()!=ReferralLinkStatus.ACTIVE||promotion.getStatus()!=AgentPromotionStatus.ACTIVE||agent.getVerificationStatus()!=VerificationStatus.VERIFIED||agent.getStatus()!=ProfileStatus.ACTIVE||product.getStatus()!=ProductStatus.ACTIVE)throw new IllegalArgumentException("Referral attribution is no longer eligible.");
        Long productId=product.getId();boolean inCart=rows.stream().anyMatch(r->r.getVariant().getProduct().getId().equals(productId));
        if(!inCart)throw new IllegalArgumentException("Referral attribution does not match a product in this cart.");return click;
    }
    private User currentBuyer(Jwt jwt){User u=users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Buyer account not found."));if(u.getStatus()!=UserStatus.ACTIVE)throw new IllegalStateException("Buyer account is not active.");return u;}
    private String sha256(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException("SHA-256 is unavailable.",e);}}
    private CheckoutSessionResponse response(CheckoutSession s){List<CheckoutItemResponse> items=checkoutItems.findByCheckoutSessionIdOrderByIdAsc(s.getId()).stream().map(i->new CheckoutItemResponse(i.getProduct().getId(),i.getProductName(),i.getVariant().getId(),i.getSku(),i.getSeller().getBusinessName(),i.getFulfillmentType(),i.getQuantity(),i.getUnitPrice(),i.getLineSubtotal())).toList();String agentCode=s.getReferralClick()==null?null:s.getReferralClick().getReferralLink().getPromotion().getAgent().getAgentCode();Long attributed=s.getAttributedProduct()==null?null:s.getAttributedProduct().getId();return new CheckoutSessionResponse(s.getId(),s.getStatus(),s.getSubtotal(),s.getShippingAmount(),s.getTotalAmount(),s.getExpiresAt(),s.getAddress()==null?null:s.getAddress().getId(),s.getRecipientName(),s.getCity(),s.getCountry(),agentCode,attributed,items,shippingService.shipmentResponses(s.getId()));}
}
