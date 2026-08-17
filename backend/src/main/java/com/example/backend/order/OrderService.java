package com.example.backend.order;

import com.example.backend.cart.*;
import com.example.backend.catalog.inventory.InventoryService;
import com.example.backend.checkout.*;
import com.example.backend.checkout.CheckoutStatus;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.PlatformFeeService;
import com.example.backend.finance.engine.FinancialEngineService;
import com.example.backend.order.dto.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.*;
import com.example.backend.shipping.*;
import com.example.backend.user.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderService {

    private final MarketplaceOrderRepository orders;
    private final SellerOrderRepository sellerOrders;
    private final OrderItemRepository orderItems;

    private final CheckoutSessionRepository checkoutSessions;
    private final CheckoutItemRepository checkoutItems;
    private final CheckoutShipmentGroupRepository shipmentGroups;

    private final InventoryService inventoryService;
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final UserRepository users;
    private final SellerProfileRepository sellers;

    private final ShipmentService shipmentService;
    private final PlatformFeeService platformFeeService;
    private final FinancialEngineService financialEngineService;

    private final int paymentWindowMinutes;

    public OrderService(
            MarketplaceOrderRepository orders,
            SellerOrderRepository sellerOrders,
            OrderItemRepository orderItems,
            CheckoutSessionRepository checkoutSessions,
            CheckoutItemRepository checkoutItems,
            CheckoutShipmentGroupRepository shipmentGroups,
            InventoryService inventoryService,
            CartRepository carts,
            CartItemRepository cartItems,
            UserRepository users,
            SellerProfileRepository sellers,
            ShipmentService shipmentService,
            PlatformFeeService platformFeeService,
            FinancialEngineService financialEngineService,
            @Value("${app.order.payment-window-minutes:30}") int paymentWindowMinutes
    ) {
        this.orders = orders;
        this.sellerOrders = sellerOrders;
        this.orderItems = orderItems;

        this.checkoutSessions = checkoutSessions;
        this.checkoutItems = checkoutItems;
        this.shipmentGroups = shipmentGroups;

        this.inventoryService = inventoryService;
        this.carts = carts;
        this.cartItems = cartItems;
        this.users = users;
        this.sellers = sellers;

        this.shipmentService = shipmentService;
        this.platformFeeService = platformFeeService;
        this.financialEngineService = financialEngineService;

        this.paymentWindowMinutes = paymentWindowMinutes;
    }

    @Transactional
    public BuyerOrderResponse create(Jwt jwt, CreateOrderRequest request) {

        User buyer = currentBuyer(jwt);

        CheckoutSession checkout =
                checkoutSessions
                        .findByIdAndBuyerId(request.checkoutSessionId(), buyer.getId())
                        .orElseThrow(
                                () -> new ResourceNotFoundException(
                                        "Checkout session not found."
                                )
                        );

        Optional<MarketplaceOrder> existing =
                orders.findByCheckoutSessionId(checkout.getId());

        if (existing.isPresent()) {
            return buyerResponse(existing.get());
        }

        if (checkout.getStatus() != CheckoutStatus.READY) {
            throw new IllegalStateException(
                    "Only a READY checkout can become an order."
            );
        }

        List<CheckoutItem> sourceItems =
                checkoutItems.findByCheckoutSessionIdOrderByIdAsc(
                        checkout.getId()
                );

        if (sourceItems.isEmpty()) {
            throw new IllegalStateException(
                    "Checkout has no items."
            );
        }

        if (checkout.getExpiresAt().isBefore(Instant.now())) {
            releaseCheckoutReservation(
                    checkout,
                    sourceItems,
                    CheckoutStatus.EXPIRED
            );

            throw new IllegalStateException(
                    "Checkout reservation has expired. Create a new checkout."
            );
        }

        List<CheckoutShipmentGroup> sourceGroups =
                shipmentGroups.findByCheckoutSessionIdOrderByIdAsc(
                        checkout.getId()
                );

        if (sourceGroups.isEmpty()) {
            throw new IllegalStateException(
                    "Checkout shipping snapshot is missing."
            );
        }

        MarketplaceOrder order = new MarketplaceOrder();

        order.setOrderNumber(newOrderNumber());
        order.setBuyer(buyer);
        order.setCheckoutSession(checkout);
        order.setStatus(OrderStatus.PENDING_PAYMENT);

        order.setSubtotal(checkout.getSubtotal());
        order.setShippingAmount(checkout.getShippingAmount());
        order.setTotalAmount(checkout.getTotalAmount());

        order.setRecipientName(checkout.getRecipientName());
        order.setPhoneNumber(checkout.getPhoneNumber());
        order.setCountry(checkout.getCountry());
        order.setCity(checkout.getCity());
        order.setArea(checkout.getArea());
        order.setAddressLine1(checkout.getAddressLine1());
        order.setAddressLine2(checkout.getAddressLine2());
        order.setDeliveryInstructions(
                checkout.getDeliveryInstructions()
        );

        order.setReferralClick(checkout.getReferralClick());
        order.setAttributedProduct(
                checkout.getAttributedProduct()
        );

        if (checkout.getReferralClick() != null) {
            var link =
                    checkout.getReferralClick().getReferralLink();

            order.setReferralCodeSnapshot(
                    link.getReferralCode()
            );

            order.setAgentCodeSnapshot(
                    link
                            .getPromotion()
                            .getAgent()
                            .getAgentCode()
            );
        }

        order.setPaymentDueAt(
                Instant.now()
                        .plusSeconds(paymentWindowMinutes * 60L)
        );

        orders.saveAndFlush(order);

        Map<String, SellerOrder> sellerOrderByGroup =
                new LinkedHashMap<>();

        for (CheckoutShipmentGroup group : sourceGroups) {

            BigDecimal itemSubtotal =
                    sourceItems.stream()
                            .filter(
                                    item ->
                                            item
                                                    .getSeller()
                                                    .getId()
                                                    .equals(
                                                            group
                                                                    .getSeller()
                                                                    .getId()
                                                    )
                                                    &&
                                                    item.getFulfillmentType()
                                                            ==
                                                            group.getFulfillmentType()
                            )
                            .map(CheckoutItem::getLineSubtotal)
                            .reduce(
                                    BigDecimal.ZERO,
                                    BigDecimal::add
                            );

            SellerOrder sellerOrder =
                    new SellerOrder();

            sellerOrder.setOrder(order);
            sellerOrder.setSeller(group.getSeller());
            sellerOrder.setSellerName(
                    group.getSellerName()
            );
            sellerOrder.setFulfillmentType(
                    group.getFulfillmentType()
            );

            if (group.getShippingZone() != null) {
                sellerOrder.setShippingZoneCode(
                        group
                                .getShippingZone()
                                .getCode()
                );

                sellerOrder.setShippingZoneName(
                        group
                                .getShippingZone()
                                .getName()
                );
            }

            sellerOrder.setItemSubtotal(itemSubtotal);

            /*
             * 21A financial snapshots.
             *
             * These values are populated after OrderItems
             * are created and their individual financial
             * splits have been calculated.
             */
            sellerOrder.setAgentCommissionAmount(
                    BigDecimal.ZERO
            );

            sellerOrder.setPlatformFeeAmount(
                    BigDecimal.ZERO
            );

            sellerOrder.setSellerProductAmount(
                    BigDecimal.ZERO
            );

            sellerOrder.setShippingAmount(
                    group.getShippingAmount()
            );

            sellerOrder.setTotalAmount(
                    itemSubtotal.add(
                            group.getShippingAmount()
                    )
            );

            sellerOrder.setStatus(
                    SellerOrderStatus.PENDING_PAYMENT
            );

            SellerOrder savedSellerOrder =
                    sellerOrders.saveAndFlush(
                            sellerOrder
                    );

            /*
             * Existing Phase 18/19 shipment integration.
             * Keep this intact.
             */
            shipmentService.createInitialShipment(
                    savedSellerOrder
            );

            sellerOrderByGroup.put(
                    groupKey(
                            group.getSeller().getId(),
                            group
                                    .getFulfillmentType()
                                    .name()
                    ),
                    savedSellerOrder
            );
        }

        Long attributedProductId =
                checkout.getAttributedProduct() == null
                        ? null
                        : checkout
                                .getAttributedProduct()
                                .getId();

        /*
         * Aggregate financial values per SellerOrder.
         */
        Map<Long, BigDecimal> commissionsBySellerOrder =
                new HashMap<>();

        Map<Long, BigDecimal> feesBySellerOrder =
                new HashMap<>();

        Map<Long, BigDecimal> sellerAmountsBySellerOrder =
                new HashMap<>();

        for (CheckoutItem source : sourceItems) {

            SellerOrder sellerOrder =
                    sellerOrderByGroup.get(
                            groupKey(
                                    source
                                            .getSeller()
                                            .getId(),
                                    source
                                            .getFulfillmentType()
                                            .name()
                            )
                    );

            if (sellerOrder == null) {
                throw new IllegalStateException(
                        "Seller shipment snapshot is inconsistent."
                );
            }

            boolean attributed =
                    attributedProductId != null
                            &&
                            source
                                    .getProduct()
                                    .getId()
                                    .equals(
                                            attributedProductId
                                    );

            /*
             * Agent commission is a fixed monetary amount
             * configured on the Product.
             *
             * If quantity > 1, commission is multiplied by
             * quantity.
             */
            BigDecimal commission =
                    attributed
                            ? source
                                    .getProduct()
                                    .getAgentCommission()
                                    .multiply(
                                            BigDecimal.valueOf(
                                                    source.getQuantity()
                                            )
                                    )
                            : BigDecimal.ZERO;

            /*
             * NexaMarket platform fee.
             *
             * Current development rate = 5%.
             *
             * IMPORTANT:
             * Fee is calculated on PRODUCT REVENUE ONLY.
             * Shipping is excluded.
             */
            BigDecimal platformFee =
                    platformFeeService.calculateFee(
                            source.getLineSubtotal()
                    );

            /*
             * Seller product proceeds.
             *
             * Shipping is NOT included here.
             */
            BigDecimal sellerAmount =
                    source
                            .getLineSubtotal()
                            .subtract(commission)
                            .subtract(platformFee);

            if (sellerAmount.signum() < 0) {
                throw new IllegalStateException(
                        "Financial split is invalid for "
                                + source.getProductName()
                                + "."
                );
            }

            OrderItem item =
                    new OrderItem();

            item.setOrder(order);
            item.setSellerOrder(sellerOrder);
            item.setProduct(source.getProduct());
            item.setVariant(source.getVariant());
            item.setSeller(source.getSeller());

            item.setProductName(
                    source.getProductName()
            );

            item.setSku(
                    source.getSku()
            );

            item.setSellerName(
                    source
                            .getSeller()
                            .getBusinessName()
            );

            item.setFulfillmentType(
                    source.getFulfillmentType()
            );

            item.setQuantity(
                    source.getQuantity()
            );

            item.setUnitPrice(
                    source.getUnitPrice()
            );

            item.setLineSubtotal(
                    source.getLineSubtotal()
            );

            item.setAttributed(
                    attributed
            );

            /*
             * 21A financial snapshot values.
             */
            item.setAgentCommissionSnapshot(
                    commission
            );

            item.setPlatformFeeSnapshot(
                    platformFee
            );

            item.setSellerAmountSnapshot(
                    sellerAmount
            );

            orderItems.save(item);

            commissionsBySellerOrder.merge(
                    sellerOrder.getId(),
                    commission,
                    BigDecimal::add
            );

            feesBySellerOrder.merge(
                    sellerOrder.getId(),
                    platformFee,
                    BigDecimal::add
            );

            sellerAmountsBySellerOrder.merge(
                    sellerOrder.getId(),
                    sellerAmount,
                    BigDecimal::add
            );
        }

        /*
         * Store final SellerOrder-level financial snapshots.
         */
        for (
                SellerOrder sellerOrder :
                sellerOrderByGroup.values()
        ) {

            sellerOrder.setAgentCommissionAmount(
                    commissionsBySellerOrder
                            .getOrDefault(
                                    sellerOrder.getId(),
                                    BigDecimal.ZERO
                            )
            );

            sellerOrder.setPlatformFeeAmount(
                    feesBySellerOrder
                            .getOrDefault(
                                    sellerOrder.getId(),
                                    BigDecimal.ZERO
                            )
            );

            sellerOrder.setSellerProductAmount(
                    sellerAmountsBySellerOrder
                            .getOrDefault(
                                    sellerOrder.getId(),
                                    BigDecimal.ZERO
                            )
            );
        }


        /*
         * Milestone 22A Financial Engine.
         *
         * Create the financial snapshot only after all
         * SellerOrder commercial values have been finalized.
         */
        for (SellerOrder sellerOrder : sellerOrderByGroup.values()) {
            financialEngineService.createInitialSnapshot(
                    sellerOrder
            );
        }
        checkout.setStatus(
                CheckoutStatus.COMPLETED
        );

        carts
                .findByBuyerId(buyer.getId())
                .ifPresent(
                        cart ->
                                cartItems.deleteByCartId(
                                        cart.getId()
                                )
                );

        return buyerResponse(order);
    }

    @Transactional(readOnly = true)
    public List<BuyerOrderListItemResponse> buyerOrders(
            Jwt jwt
    ) {

        User buyer =
                currentBuyer(jwt);

        return orders
                .findByBuyerIdOrderByCreatedAtDesc(
                        buyer.getId()
                )
                .stream()
                .map(
                        order ->
                                new BuyerOrderListItemResponse(
                                        order.getId(),
                                        order.getOrderNumber(),
                                        order.getStatus(),
                                        order.getTotalAmount(),
                                        orderItems
                                                .findByOrderIdOrderByIdAsc(
                                                        order.getId()
                                                )
                                                .stream()
                                                .mapToInt(
                                                        OrderItem::getQuantity
                                                )
                                                .sum(),
                                        order.getPaymentDueAt(),
                                        order.getCreatedAt()
                                )
                )
                .toList();
    }

    @Transactional(readOnly = true)
    public BuyerOrderResponse buyerOrder(
            Jwt jwt,
            Long id
    ) {

        User buyer =
                currentBuyer(jwt);

        return buyerResponse(
                orders
                        .findByIdAndBuyerId(
                                id,
                                buyer.getId()
                        )
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Order not found."
                                        )
                        )
        );
    }

    @Transactional
    public BuyerOrderResponse cancelBuyerOrder(
            Jwt jwt,
            Long id
    ) {

        User buyer =
                currentBuyer(jwt);

        MarketplaceOrder order =
                orders
                        .findByIdAndBuyerId(
                                id,
                                buyer.getId()
                        )
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Order not found."
                                        )
                        );

        if (
                order.getStatus()
                        == OrderStatus.CANCELLED
                        ||
                        order.getStatus()
                                == OrderStatus.PAYMENT_EXPIRED
        ) {
            return buyerResponse(order);
        }

        if (
                order.getStatus()
                        != OrderStatus.PENDING_PAYMENT
        ) {
            throw new IllegalStateException(
                    "This order can no longer be cancelled by the buyer."
            );
        }

        releaseOrderReservation(
                order,
                OrderStatus.CANCELLED
        );

        return buyerResponse(order);
    }

    @Transactional(readOnly = true)
    public List<SellerOrderResponse> sellerOrders(
            Jwt jwt
    ) {

        SellerProfile seller =
                currentVerifiedSeller(jwt);

        return sellerOrders
                .findBySellerIdOrderByCreatedAtDesc(
                        seller.getId()
                )
                .stream()
                .map(this::sellerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SellerOrderResponse sellerOrder(
            Jwt jwt,
            Long id
    ) {

        SellerProfile seller =
                currentVerifiedSeller(jwt);

        return sellerResponse(
                sellerOrders
                        .findByIdAndSellerId(
                                id,
                                seller.getId()
                        )
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Seller order not found."
                                        )
                        )
        );
    }

    @Scheduled(
            fixedDelayString =
                    "${app.order.expiry-scan-ms:60000}"
    )
    @Transactional
    public void expirePendingPayments() {

        for (
                MarketplaceOrder order :
                orders
                        .findByStatusAndPaymentDueAtBefore(
                                OrderStatus.PENDING_PAYMENT,
                                Instant.now()
                        )
        ) {
            releaseOrderReservation(
                    order,
                    OrderStatus.PAYMENT_EXPIRED
            );
        }
    }

    private void releaseOrderReservation(
            MarketplaceOrder order,
            OrderStatus target
    ) {

        if (
                order.getStatus()
                        != OrderStatus.PENDING_PAYMENT
        ) {
            return;
        }

        for (
                OrderItem item :
                orderItems
                        .findByOrderIdOrderByIdAsc(
                                order.getId()
                        )
        ) {
            inventoryService.releaseReservation(
                    item
                            .getVariant()
                            .getId(),
                    item.getQuantity(),
                    "ORDER-"
                            + order.getOrderNumber()
            );
        }

        order.setStatus(target);

        for (
                SellerOrder sellerOrder :
                sellerOrders
                        .findByOrderIdOrderByIdAsc(
                                order.getId()
                        )
        ) {
            sellerOrder.setStatus(
                    SellerOrderStatus.CANCELLED
            );

            /*
             * Milestone 22A:
             * close the unpaid financial lifecycle.
             */
            financialEngineService.cancelUnpaid(
                    sellerOrder.getId(),
                    "Order closed before payment: "
                            + target.name()
            );

            shipmentService.cancelIfPending(
                    sellerOrder,
                    "Order closed before payment: "
                            + target.name()
            );
        }
    }

    private void releaseCheckoutReservation(
            CheckoutSession checkout,
            List<CheckoutItem> items,
            CheckoutStatus target
    ) {

        for (CheckoutItem item : items) {
            inventoryService.releaseReservation(
                    item
                            .getVariant()
                            .getId(),
                    item.getQuantity(),
                    "CHECKOUT-"
                            + checkout.getId()
            );
        }

        checkout.setStatus(target);
    }

    /*
     * IMPORTANT:
     *
     * Buyer response intentionally remains unchanged.
     *
     * Platform fee and Seller financial proceeds are
     * INTERNAL marketplace accounting values.
     *
     * They are exposed only through Seller/Admin finance
     * APIs.
     */
    private BuyerOrderResponse buyerResponse(
            MarketplaceOrder order
    ) {

        List<OrderItemResponse> items =
                orderItems
                        .findByOrderIdOrderByIdAsc(
                                order.getId()
                        )
                        .stream()
                        .map(
                                item ->
                                        new OrderItemResponse(
                                                item.getId(),
                                                item
                                                        .getProduct()
                                                        .getId(),
                                                item.getProductName(),
                                                item
                                                        .getVariant()
                                                        .getId(),
                                                item.getSku(),
                                                item.getSellerName(),
                                                item.getFulfillmentType(),
                                                item.getQuantity(),
                                                item.getUnitPrice(),
                                                item.getLineSubtotal(),
                                                item.getAgentCommissionSnapshot(),
                                                item.isAttributed()
                                        )
                        )
                        .toList();

        List<SellerOrderSummaryResponse> groups =
                sellerOrders
                        .findByOrderIdOrderByIdAsc(
                                order.getId()
                        )
                        .stream()
                        .map(
                                sellerOrder ->
                                        new SellerOrderSummaryResponse(
                                                sellerOrder.getId(),
                                                sellerOrder
                                                        .getSeller()
                                                        .getId(),
                                                sellerOrder.getSellerName(),
                                                sellerOrder.getFulfillmentType(),
                                                sellerOrder.getShippingZoneCode(),
                                                sellerOrder.getShippingZoneName(),
                                                sellerOrder.getItemSubtotal(),
                                                sellerOrder.getShippingAmount(),
                                                sellerOrder.getTotalAmount(),
                                                sellerOrder.getStatus()
                                        )
                        )
                        .toList();

        Long attributed =
                order.getAttributedProduct() == null
                        ? null
                        : order
                                .getAttributedProduct()
                                .getId();

        return new BuyerOrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getSubtotal(),
                order.getShippingAmount(),
                order.getTotalAmount(),
                order.getPaymentDueAt(),
                order.getRecipientName(),
                order.getPhoneNumber(),
                order.getCountry(),
                order.getCity(),
                order.getArea(),
                order.getAddressLine1(),
                order.getAddressLine2(),
                order.getDeliveryInstructions(),
                order.getAgentCodeSnapshot(),
                order.getReferralCodeSnapshot(),
                attributed,
                groups,
                items,
                order.getCreatedAt()
        );
    }

    private SellerOrderResponse sellerResponse(
            SellerOrder sellerOrder
    ) {

        MarketplaceOrder order =
                sellerOrder.getOrder();

        List<SellerOrderItemResponse> items =
                orderItems
                        .findBySellerOrderIdOrderByIdAsc(
                                sellerOrder.getId()
                        )
                        .stream()
                        .map(
                                item ->
                                        new SellerOrderItemResponse(
                                                item.getId(),
                                                item
                                                        .getProduct()
                                                        .getId(),
                                                item.getProductName(),
                                                item
                                                        .getVariant()
                                                        .getId(),
                                                item.getSku(),
                                                item.getQuantity(),
                                                item.getUnitPrice(),
                                                item.getLineSubtotal()
                                        )
                        )
                        .toList();

        return new SellerOrderResponse(
                sellerOrder.getId(),
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                sellerOrder.getStatus(),
                sellerOrder.getFulfillmentType(),
                sellerOrder.getShippingZoneCode(),
                sellerOrder.getShippingZoneName(),
                sellerOrder.getItemSubtotal(),
                sellerOrder.getShippingAmount(),
                sellerOrder.getTotalAmount(),
                order.getRecipientName(),
                order.getPhoneNumber(),
                order.getCountry(),
                order.getCity(),
                order.getArea(),
                order.getAddressLine1(),
                order.getAddressLine2(),
                order.getDeliveryInstructions(),
                order.getPaymentDueAt(),
                items,
                sellerOrder.getCreatedAt()
        );
    }

    private User currentBuyer(
            Jwt jwt
    ) {

        User user =
                users
                        .findById(
                                Long.valueOf(
                                        jwt.getSubject()
                                )
                        )
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Buyer account not found."
                                        )
                        );

        if (
                user.getStatus()
                        != UserStatus.ACTIVE
        ) {
            throw new IllegalStateException(
                    "Buyer account is not active."
            );
        }

        return user;
    }

    private SellerProfile currentVerifiedSeller(
            Jwt jwt
    ) {

        SellerProfile seller =
                sellers
                        .findByUserId(
                                Long.valueOf(
                                        jwt.getSubject()
                                )
                        )
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Seller profile not found."
                                        )
                        );

        if (
                seller.getVerificationStatus()
                        != VerificationStatus.VERIFIED
                        ||
                        seller.getStatus()
                                != ProfileStatus.ACTIVE
        ) {
            throw new IllegalStateException(
                    "Seller account must be active and verified."
            );
        }

        return seller;
    }

    private String groupKey(
            Long sellerId,
            String fulfillment
    ) {
        return sellerId
                + "|"
                + fulfillment;
    }

    private String newOrderNumber() {

        String day =
                LocalDate
                        .now(ZoneOffset.UTC)
                        .format(
                                DateTimeFormatter.BASIC_ISO_DATE
                        );

        return "NX-"
                + day
                + "-"
                + UUID
                        .randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase(
                                Locale.ROOT
                        );
    }
}
