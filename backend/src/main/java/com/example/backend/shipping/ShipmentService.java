package com.example.backend.shipping;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.FinancialEngineService;
import com.example.backend.order.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.*;
import com.example.backend.shipping.dto.*;
import com.example.backend.user.*;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import com.example.backend.trustsafety.RiskDetectionService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class ShipmentService {

    private final ShipmentRepository shipments;
    private final ShipmentEventRepository events;
    private final DeliveryProofRepository proofs;
    private final MarketplaceOrderRepository orders;
    private final UserRepository users;
    private final SellerProfileRepository sellers;
    private final FinancialEngineService financialEngineService;
    private final NotificationService notificationService;
    private final RiskDetectionService riskDetectionService;

    public ShipmentService(
            ShipmentRepository shipments,
            ShipmentEventRepository events,
            DeliveryProofRepository proofs,
            MarketplaceOrderRepository orders,
            UserRepository users,
            SellerProfileRepository sellers,
            FinancialEngineService financialEngineService,
            NotificationService notificationService,
            RiskDetectionService riskDetectionService
    ) {
        this.shipments = shipments;
        this.events = events;
        this.proofs = proofs;
        this.orders = orders;
        this.users = users;
        this.sellers = sellers;
        this.financialEngineService = financialEngineService;
        this.notificationService = notificationService;
        this.riskDetectionService = riskDetectionService;
    }

    @Transactional
    public Shipment createInitialShipment(SellerOrder sellerOrder) {
        return shipments.findBySellerOrderId(sellerOrder.getId()).orElseGet(() -> {
            Shipment shipment = new Shipment();

            shipment.setSellerOrder(sellerOrder);
            shipment.setStatus(ShipmentStatus.PENDING);
            shipment.setFulfillmentType(sellerOrder.getFulfillmentType());
            shipment.setShippingZoneCode(sellerOrder.getShippingZoneCode());
            shipment.setShippingZoneName(sellerOrder.getShippingZoneName());
            shipment.setShippingAmount(sellerOrder.getShippingAmount());

            Shipment saved = shipments.saveAndFlush(shipment);

            addEvent(
                    saved,
                    ShipmentStatus.PENDING,
                    "SHIPMENT_CREATED",
                    "Shipment created from seller order."
            );

            return saved;
        });
    }

    @Transactional
    public void cancelIfPending(SellerOrder sellerOrder, String note) {
        shipments.findBySellerOrderId(sellerOrder.getId()).ifPresent(shipment -> {
            if (shipment.getStatus() != ShipmentStatus.PENDING) {
                return;
            }

            shipment.setStatus(ShipmentStatus.CANCELLED);

            addEvent(
                    shipment,
                    ShipmentStatus.CANCELLED,
                    "SHIPMENT_CANCELLED",
                    note
            );
        });
    }

    @Transactional
    public ShipmentResponse sellerTransition(
            Jwt jwt,
            Long sellerOrderId,
            ShipmentTransitionRequest request
    ) {
        SellerProfile seller = currentVerifiedSeller(jwt);

        Shipment shipment = shipments.findBySellerOrderId(sellerOrderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Shipment not found.")
                );

        if (!shipment.getSellerOrder()
                .getSeller()
                .getId()
                .equals(seller.getId())) {

            throw new ResourceNotFoundException("Shipment not found.");
        }

        if (request.status() != ShipmentStatus.READY_FOR_PICKUP) {
            throw new IllegalArgumentException(
                    "Seller may only mark a shipment READY_FOR_PICKUP."
            );
        }

        transition(
                shipment,
                ShipmentStatus.READY_FOR_PICKUP,
                request.note(),
                "SELLER_MARKED_READY"
        );

        syncSellerOrderStatus(shipment);
        notifyShipmentTransition(shipment, ShipmentStatus.READY_FOR_PICKUP);

        return response(shipment);
    }

    @Transactional
    public ShipmentResponse adminTransition(
            Long shipmentId,
            ShipmentTransitionRequest request
    ) {
        Shipment shipment = shipments.findById(shipmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Shipment not found.")
                );

        ShipmentStatus target = request.status();

        transition(
                shipment,
                target,
                request.note(),
                "SHIPMENT_STATUS_CHANGED"
        );

        syncSellerOrderStatus(shipment);

        /*
         * Milestone 22A
         *
         * Delivery changes the settlement lifecycle,
         * but DOES NOT mean payment has been received.
         *
         * If the order is still unpaid, FinancialEngineService
         * will move the snapshot to AWAITING_PAYMENT.
         *
         * If payment has already been confirmed, it will become
         * ELIGIBLE for settlement.
         */
        if (target == ShipmentStatus.DELIVERED) {
            financialEngineService.markDelivered(
                    shipment.getSellerOrder().getId()
            );
        }

        notifyShipmentTransition(shipment, target);

        return response(shipment);
    }

    @Transactional
    public ShipmentResponse adminCaptureDeliveryProof(
            Long shipmentId,
            DeliveryProofRequest request
    ) {
        Shipment shipment = shipments.findById(shipmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Shipment not found.")
                );

        if (shipment.getStatus() != ShipmentStatus.DELIVERED) {
            throw new IllegalStateException(
                    "Delivery proof can only be captured for a DELIVERED shipment."
            );
        }

        if (proofs.findByShipmentId(shipmentId).isPresent()) {
            throw new IllegalStateException(
                    "Delivery proof has already been captured for this shipment."
            );
        }

        DeliveryProof proof = new DeliveryProof();

        proof.setShipment(shipment);
        proof.setProofType(
                request.proofType().trim().toUpperCase()
        );
        proof.setReferenceUrl(
                blankToNull(request.referenceUrl())
        );
        proof.setRecipientName(
                blankToNull(request.recipientName())
        );
        proof.setNotes(
                blankToNull(request.notes())
        );
        proof.setCapturedAt(Instant.now());

        proofs.saveAndFlush(proof);

        addEvent(
                shipment,
                ShipmentStatus.DELIVERED,
                "DELIVERY_PROOF_CAPTURED",
                "Delivery proof recorded."
        );

        return response(shipment);
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> buyerOrderShipments(
            Jwt jwt,
            Long orderId
    ) {
        User buyer = currentBuyer(jwt);

        MarketplaceOrder order = orders
                .findByIdAndBuyerId(orderId, buyer.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found.")
                );

        return shipments
                .findBySellerOrderOrderIdOrderByIdAsc(order.getId())
                .stream()
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse sellerOrderShipment(
            Jwt jwt,
            Long sellerOrderId
    ) {
        SellerProfile seller = currentVerifiedSeller(jwt);

        Shipment shipment = shipments
                .findBySellerOrderId(sellerOrderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Shipment not found.")
                );

        if (!shipment.getSellerOrder()
                .getSeller()
                .getId()
                .equals(seller.getId())) {

            throw new ResourceNotFoundException("Shipment not found.");
        }

        return response(shipment);
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> adminShipments() {
        return shipments
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse adminShipment(Long id) {
        return response(
                shipments.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Shipment not found."
                                )
                        )
        );
    }

    private void transition(
            Shipment shipment,
            ShipmentStatus target,
            String note,
            String eventType
    ) {
        ShipmentStatus current = shipment.getStatus();

        if (current == target) {
            throw new IllegalStateException(
                    "Shipment is already " + target + "."
            );
        }

        if (!allowedTargets(current).contains(target)) {
            throw new IllegalStateException(
                    "Invalid shipment transition: "
                            + current
                            + " -> "
                            + target
                            + "."
            );
        }

        shipment.setStatus(target);

        addEvent(
                shipment,
                target,
                eventType,
                blankToNull(note)
        );
    }

    private Set<ShipmentStatus> allowedTargets(
            ShipmentStatus current
    ) {
        return switch (current) {

            case PENDING ->
                    EnumSet.of(
                            ShipmentStatus.READY_FOR_PICKUP,
                            ShipmentStatus.CANCELLED
                    );

            case READY_FOR_PICKUP ->
                    EnumSet.of(
                            ShipmentStatus.PICKED_UP,
                            ShipmentStatus.CANCELLED
                    );

            case PICKED_UP ->
                    EnumSet.of(
                            ShipmentStatus.IN_TRANSIT,
                            ShipmentStatus.FAILED_DELIVERY
                    );

            case IN_TRANSIT ->
                    EnumSet.of(
                            ShipmentStatus.OUT_FOR_DELIVERY,
                            ShipmentStatus.FAILED_DELIVERY
                    );

            case OUT_FOR_DELIVERY ->
                    EnumSet.of(
                            ShipmentStatus.DELIVERED,
                            ShipmentStatus.FAILED_DELIVERY
                    );

            case FAILED_DELIVERY ->
                    EnumSet.of(
                            ShipmentStatus.OUT_FOR_DELIVERY,
                            ShipmentStatus.RETURNED
                    );

            case DELIVERED,
                 RETURNED,
                 CANCELLED ->
                    EnumSet.noneOf(ShipmentStatus.class);
        };
    }

    private void syncSellerOrderStatus(
            Shipment shipment
    ) {
        SellerOrder sellerOrder = shipment.getSellerOrder();

        switch (shipment.getStatus()) {

            case READY_FOR_PICKUP ->
                    sellerOrder.setStatus(
                            SellerOrderStatus.READY_FOR_DISPATCH
                    );

            case PICKED_UP,
                 IN_TRANSIT,
                 OUT_FOR_DELIVERY,
                 FAILED_DELIVERY ->
                    sellerOrder.setStatus(
                            SellerOrderStatus.SHIPPED
                    );

            case DELIVERED ->
                    sellerOrder.setStatus(
                            SellerOrderStatus.DELIVERED
                    );

            case RETURNED,
                 CANCELLED ->
                    sellerOrder.setStatus(
                            SellerOrderStatus.CANCELLED
                    );

            case PENDING -> {
            }
        }
    }

    private void notifyShipmentTransition(Shipment shipment, ShipmentStatus status) {
        SellerOrder sellerOrder = shipment.getSellerOrder();
        MarketplaceOrder order = sellerOrder.getOrder();
        NotificationSeverity severity = switch (status) {
            case DELIVERED -> NotificationSeverity.SUCCESS;
            case FAILED_DELIVERY, RETURNED, CANCELLED -> NotificationSeverity.ERROR;
            case READY_FOR_PICKUP -> NotificationSeverity.WARNING;
            default -> NotificationSeverity.INFO;
        };
        String title = switch (status) {
            case READY_FOR_PICKUP -> "Order ready for pickup";
            case PICKED_UP -> "Shipment picked up";
            case IN_TRANSIT -> "Shipment in transit";
            case OUT_FOR_DELIVERY -> "Out for delivery";
            case DELIVERED -> "Order delivered";
            case FAILED_DELIVERY -> "Delivery attempt failed";
            case RETURNED -> "Shipment returned";
            case CANCELLED -> "Shipment cancelled";
            default -> "Shipment updated";
        };
        String readableStatus = status.name().toLowerCase().replace('_', ' ');
        notificationService.notifyUser(order.getBuyer().getId(), NotificationType.SHIPMENT, severity, title,
                "Shipment for order " + order.getOrderNumber() + " is " + readableStatus + ".",
                "SHIPMENT", shipment.getId().toString(), "/buyer/orders/" + order.getId(), null,
                "shipment:" + shipment.getId() + ":" + status + ":buyer");

        if (status != ShipmentStatus.READY_FOR_PICKUP) {
            notificationService.notifyUser(sellerOrder.getSeller().getUser().getId(), NotificationType.SHIPMENT, severity, title,
                    "Shipment for order " + order.getOrderNumber() + " is " + readableStatus + ".",
                    "SHIPMENT", shipment.getId().toString(), "/seller/orders/" + sellerOrder.getId(), null,
                    "shipment:" + shipment.getId() + ":" + status + ":seller");
        }
        if (status == ShipmentStatus.FAILED_DELIVERY) {
            notificationService.notifyActiveAdmins(NotificationType.SHIPMENT, NotificationSeverity.ERROR,
                    "Delivery exception", "Delivery failed for order " + order.getOrderNumber() + ".",
                    "SHIPMENT", shipment.getId().toString(), "/admin/shipping", null,
                    "shipment:" + shipment.getId() + ":FAILED_DELIVERY");
        }
        if (status == ShipmentStatus.FAILED_DELIVERY || status == ShipmentStatus.RETURNED) riskDetectionService.shipmentException(shipment);
    }

    private void addEvent(
            Shipment shipment,
            ShipmentStatus status,
            String eventType,
            String note
    ) {
        ShipmentEvent event = new ShipmentEvent();

        event.setShipment(shipment);
        event.setStatus(status);
        event.setEventType(eventType);
        event.setNote(note);
        event.setOccurredAt(Instant.now());

        events.save(event);
    }

    private ShipmentResponse response(
            Shipment shipment
    ) {
        SellerOrder sellerOrder = shipment.getSellerOrder();
        MarketplaceOrder order = sellerOrder.getOrder();

        List<ShipmentEventResponse> eventResponses =
                events.findByShipmentIdOrderByOccurredAtAscIdAsc(
                                shipment.getId()
                        )
                        .stream()
                        .map(event ->
                                new ShipmentEventResponse(
                                        event.getId(),
                                        event.getStatus(),
                                        event.getEventType(),
                                        event.getNote(),
                                        event.getOccurredAt()
                                )
                        )
                        .toList();

        DeliveryProofResponse proofResponse =
                proofs.findByShipmentId(shipment.getId())
                        .map(proof ->
                                new DeliveryProofResponse(
                                        proof.getId(),
                                        proof.getProofType(),
                                        proof.getReferenceUrl(),
                                        proof.getRecipientName(),
                                        proof.getNotes(),
                                        proof.getCapturedAt()
                                )
                        )
                        .orElse(null);

        return new ShipmentResponse(
                shipment.getId(),
                sellerOrder.getId(),
                order.getId(),
                order.getOrderNumber(),
                sellerOrder.getSellerName(),
                shipment.getStatus(),
                shipment.getFulfillmentType(),
                shipment.getShippingZoneCode(),
                shipment.getShippingZoneName(),
                shipment.getShippingAmount(),
                eventResponses,
                proofResponse,
                shipment.getCreatedAt(),
                shipment.getUpdatedAt()
        );
    }

    private User currentBuyer(Jwt jwt) {
        User user = users
                .findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Buyer account not found."
                        )
                );

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Buyer account is not active."
            );
        }

        return user;
    }

    private SellerProfile currentVerifiedSeller(
            Jwt jwt
    ) {
        SellerProfile seller = sellers
                .findByUserId(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Seller profile not found."
                        )
                );

        if (seller.getVerificationStatus()
                != VerificationStatus.VERIFIED
                || seller.getStatus()
                != ProfileStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Seller account must be active and verified."
            );
        }

        return seller;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
