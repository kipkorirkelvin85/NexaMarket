package com.example.backend.shipping;

import com.example.backend.address.BuyerAddress;
import com.example.backend.cart.CartItem;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.shipping.dto.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class ShippingService {
    private final ShippingZoneRepository zones;
    private final ShippingRateRepository platformRates;
    private final SellerShippingRateRepository sellerRates;
    private final SellerProfileRepository sellers;
    private final CheckoutShipmentGroupRepository shipmentGroups;

    public ShippingService(ShippingZoneRepository zones,
                           ShippingRateRepository platformRates,
                           SellerShippingRateRepository sellerRates,
                           SellerProfileRepository sellers,
                           CheckoutShipmentGroupRepository shipmentGroups) {
        this.zones = zones;
        this.platformRates = platformRates;
        this.sellerRates = sellerRates;
        this.sellers = sellers;
        this.shipmentGroups = shipmentGroups;
    }

    public boolean requiresDelivery(List<CartItem> items) {
        return items.stream().anyMatch(i -> requiresDelivery(i.getVariant().getProduct().getFulfillmentType()));
    }

    public boolean requiresDelivery(FulfillmentType type) {
        return type == FulfillmentType.STANDARD_DELIVERY || type == FulfillmentType.LOCAL_DELIVERY || type == FulfillmentType.HEAVY_DELIVERY;
    }

    @Transactional(readOnly = true)
    public Quote quote(BuyerAddress address, List<CartItem> items) {
        ShippingZone destinationZone = requiresDelivery(items) ? resolveZone(address) : null;
        Map<GroupKey, MutableGroup> grouped = new LinkedHashMap<>();
        for (CartItem item : items) {
            var product = item.getVariant().getProduct();
            FulfillmentType type = product.getFulfillmentType();
            if (type == FulfillmentType.LEAD_CONTACT_SELLER) {
                throw new IllegalStateException(product.getName() + " must be purchased by contacting the seller.");
            }
            SellerProfile seller = product.getSeller();
            validateEligibility(seller, address, type, destinationZone);
            GroupKey key = new GroupKey(seller.getId(), type);
            MutableGroup group = grouped.computeIfAbsent(key, ignored -> new MutableGroup(seller, type));
            group.itemCount += item.getQuantity();
        }

        List<GroupQuote> quotes = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (MutableGroup group : grouped.values()) {
            BigDecimal fee = feeForSeller(group.seller, destinationZone, group.type);
            quotes.add(new GroupQuote(group.seller, group.type,
                    group.type == FulfillmentType.PICKUP ? null : destinationZone,
                    fee, group.itemCount));
            total = total.add(fee);
        }
        return new Quote(total, quotes);
    }

    public void persistGroups(com.example.backend.checkout.CheckoutSession session, Quote quote) {
        for (GroupQuote group : quote.groups()) {
            CheckoutShipmentGroup entity = new CheckoutShipmentGroup();
            entity.setCheckoutSession(session);
            entity.setSeller(group.seller());
            entity.setSellerName(group.seller().getBusinessName());
            entity.setFulfillmentType(group.fulfillmentType());
            entity.setShippingZone(group.zone());
            entity.setShippingAmount(group.shippingAmount());
            entity.setItemCount(group.itemCount());
            shipmentGroups.save(entity);
        }
    }

    @Transactional(readOnly = true)
    public List<CheckoutShipmentResponse> shipmentResponses(Long checkoutSessionId) {
        return shipmentGroups.findByCheckoutSessionIdOrderByIdAsc(checkoutSessionId).stream().map(g -> new CheckoutShipmentResponse(
                g.getId(), g.getSeller().getId(), g.getSellerName(), g.getFulfillmentType(),
                g.getShippingZone() == null ? null : g.getShippingZone().getId(),
                g.getShippingZone() == null ? "Pickup" : g.getShippingZone().getName(),
                g.getShippingAmount(), g.getItemCount())).toList();
    }

    // Admin controls marketplace-supported zones and the default/template rates only.
    @Transactional(readOnly = true)
    public List<ShippingZoneResponse> listZones() {
        return zones.findAll().stream()
                .sorted(Comparator.comparingInt(ShippingZone::getPriority).thenComparing(ShippingZone::getId))
                .map(this::platformResponse).toList();
    }

    @Transactional
    public ShippingZoneResponse updateRate(Long zoneId, FulfillmentType type, UpdateShippingRateRequest request) {
        validateConfigurableType(type);
        ShippingZone zone = zones.findById(zoneId).orElseThrow(() -> new ResourceNotFoundException("Shipping zone not found."));
        ShippingRate rate = platformRates.findByZoneIdAndFulfillmentType(zoneId, type).orElseGet(() -> {
            ShippingRate created = new ShippingRate();
            created.setZone(zone);
            created.setFulfillmentType(type);
            return created;
        });
        rate.setBaseFee(request.baseFee());
        rate.setActive(request.active());
        platformRates.save(rate);
        return platformResponse(zone);
    }

    @Transactional(readOnly = true)
    public List<SellerShippingZoneResponse> listSellerZones(Jwt jwt) {
        SellerProfile seller = currentVerifiedSeller(jwt);
        return zones.findAll().stream()
                .sorted(Comparator.comparingInt(ShippingZone::getPriority).thenComparing(ShippingZone::getId))
                .map(zone -> sellerResponse(seller, zone)).toList();
    }

    @Transactional
    public SellerShippingZoneResponse updateSellerRate(Jwt jwt, Long zoneId, FulfillmentType type, UpdateShippingRateRequest request) {
        validateConfigurableType(type);
        SellerProfile seller = currentVerifiedSeller(jwt);
        ShippingZone zone = zones.findById(zoneId).orElseThrow(() -> new ResourceNotFoundException("Shipping zone not found."));
        if (!zone.isActive()) throw new IllegalStateException("This shipping zone is not currently supported by NexaMarket.");

        SellerShippingRate rate = sellerRates.findBySellerIdAndZoneIdAndFulfillmentType(seller.getId(), zoneId, type).orElseGet(() -> {
            SellerShippingRate created = new SellerShippingRate();
            created.setSeller(seller);
            created.setZone(zone);
            created.setFulfillmentType(type);
            return created;
        });
        rate.setBaseFee(request.baseFee());
        rate.setActive(request.active());
        sellerRates.save(rate);
        return sellerResponse(seller, zone);
    }

    private ShippingZone resolveZone(BuyerAddress address) {
        if (address == null) throw new IllegalArgumentException("A delivery address is required for this cart.");
        return zones.findByActiveTrueOrderByPriorityAscIdAsc().stream()
                .filter(z -> equalsIgnoreCase(z.getCountry(), address.getCountry())
                        && (z.getCity() == null || z.getCity().isBlank() || equalsIgnoreCase(z.getCity(), address.getCity())))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("NexaMarket does not currently deliver to " + address.getCity() + ", " + address.getCountry() + "."));
    }

    private void validateEligibility(SellerProfile seller, BuyerAddress address, FulfillmentType type, ShippingZone zone) {
        if (type == FulfillmentType.PICKUP) return;
        if (zone == null || address == null) throw new IllegalArgumentException("A delivery address is required for this cart.");
        if (!equalsIgnoreCase(seller.getCountry(), address.getCountry())) {
            throw new IllegalStateException(seller.getBusinessName() + " does not currently deliver across countries.");
        }
        if (type == FulfillmentType.LOCAL_DELIVERY && !equalsIgnoreCase(seller.getCity(), address.getCity())) {
            throw new IllegalStateException(seller.getBusinessName() + " offers local delivery only within " + seller.getCity() + ".");
        }
    }

    private BigDecimal feeForSeller(SellerProfile seller, ShippingZone zone, FulfillmentType type) {
        if (type == FulfillmentType.PICKUP) return BigDecimal.ZERO;
        if (type == FulfillmentType.LEAD_CONTACT_SELLER) throw new IllegalStateException("Lead-contact products cannot be checked out directly.");
        if (zone == null) throw new IllegalStateException("No shipping zone was resolved for this delivery.");

        SellerShippingRate rate = sellerRates
                .findBySellerIdAndZoneIdAndFulfillmentTypeAndActiveTrue(seller.getId(), zone.getId(), type)
                .orElseThrow(() -> new IllegalStateException(seller.getBusinessName() + " does not currently offer " + type + " to " + zone.getName() + "."));
        return rate.getBaseFee();
    }

    private ShippingZoneResponse platformResponse(ShippingZone zone) {
        List<ShippingRateResponse> rateResponses = platformRates.findByZoneIdOrderByFulfillmentTypeAsc(zone.getId()).stream()
                .map(r -> new ShippingRateResponse(r.getId(), r.getFulfillmentType(), r.getBaseFee(), r.isActive())).toList();
        return new ShippingZoneResponse(zone.getId(), zone.getCode(), zone.getName(), zone.getCountry(), zone.getCity(), zone.getPriority(), zone.isActive(), rateResponses);
    }

    private SellerShippingZoneResponse sellerResponse(SellerProfile seller, ShippingZone zone) {
        Map<FulfillmentType, SellerShippingRate> existing = new EnumMap<>(FulfillmentType.class);
        sellerRates.findBySellerIdAndZoneIdOrderByFulfillmentTypeAsc(seller.getId(), zone.getId())
                .forEach(rate -> existing.put(rate.getFulfillmentType(), rate));

        List<SellerShippingRateResponse> rateResponses = Arrays.stream(FulfillmentType.values())
                .filter(this::isConfigurableType)
                .map(type -> {
                    SellerShippingRate rate = existing.get(type);
                    if (rate != null) {
                        return new SellerShippingRateResponse(rate.getId(), type, rate.getBaseFee(), rate.isActive(), rate.getBaseFee().compareTo(BigDecimal.ZERO) == 0);
                    }
                    ShippingRate template = platformRates.findByZoneIdAndFulfillmentType(zone.getId(), type).orElse(null);
                    BigDecimal fee = template == null ? BigDecimal.ZERO : template.getBaseFee();
                    boolean active = false;
                    return new SellerShippingRateResponse(null, type, fee, active, fee.compareTo(BigDecimal.ZERO) == 0);
                }).toList();

        return new SellerShippingZoneResponse(zone.getId(), zone.getCode(), zone.getName(), zone.getCountry(), zone.getCity(), zone.getPriority(), zone.isActive(), rateResponses);
    }

    private SellerProfile currentVerifiedSeller(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        SellerProfile seller = sellers.findByUserId(userId).orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        if (seller.getVerificationStatus() != VerificationStatus.VERIFIED || seller.getStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException("Seller must be active and verified before configuring delivery rates.");
        }
        return seller;
    }

    private void validateConfigurableType(FulfillmentType type) {
        if (!isConfigurableType(type)) throw new IllegalArgumentException("This fulfillment type does not use a configurable delivery rate.");
    }

    private boolean isConfigurableType(FulfillmentType type) {
        return type == FulfillmentType.STANDARD_DELIVERY || type == FulfillmentType.LOCAL_DELIVERY || type == FulfillmentType.HEAVY_DELIVERY;
    }

    private boolean equalsIgnoreCase(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private record GroupKey(Long sellerId, FulfillmentType type) {}
    private static final class MutableGroup {
        private final SellerProfile seller;
        private final FulfillmentType type;
        private int itemCount;
        private MutableGroup(SellerProfile seller, FulfillmentType type) { this.seller = seller; this.type = type; }
    }
    public record GroupQuote(SellerProfile seller, FulfillmentType fulfillmentType, ShippingZone zone, BigDecimal shippingAmount, int itemCount) {}
    public record Quote(BigDecimal totalShipping, List<GroupQuote> groups) {}
}
