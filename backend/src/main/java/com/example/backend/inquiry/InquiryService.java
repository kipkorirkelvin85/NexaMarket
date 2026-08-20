package com.example.backend.inquiry;

import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductImage;
import com.example.backend.catalog.product.ProductImageRepository;
import com.example.backend.catalog.product.ProductRepository;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.inquiry.dto.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class InquiryService {
    private final ProductInquiryRepository inquiries;
    private final ProductInquiryMessageRepository messages;
    private final ProductRepository products;
    private final ProductImageRepository images;
    private final SellerProfileRepository sellers;
    private final UserRepository users;
    private final NotificationService notificationService;

    public InquiryService(
            ProductInquiryRepository inquiries,
            ProductInquiryMessageRepository messages,
            ProductRepository products,
            ProductImageRepository images,
            SellerProfileRepository sellers,
            UserRepository users,
            NotificationService notificationService
    ) {
        this.inquiries = inquiries;
        this.messages = messages;
        this.products = products;
        this.images = images;
        this.sellers = sellers;
        this.users = users;
        this.notificationService = notificationService;
    }

    @Transactional
    public InquiryDetailResponse create(Jwt jwt, CreateInquiryRequest request) {
        User buyer = currentUser(jwt);
        Product product = products.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("This product is not currently accepting buyer inquiries.");
        }
        SellerProfile seller = product.getSeller();
        validateSeller(seller);
        if (seller.getUser().getId().equals(buyer.getId())) {
            throw new IllegalStateException("You cannot contact yourself about your own product.");
        }

        ProductInquiry inquiry = new ProductInquiry();
        inquiry.setBuyer(buyer);
        inquiry.setSeller(seller);
        inquiry.setProduct(product);
        inquiry.setStatus(InquiryStatus.OPEN);
        Instant now = Instant.now();
        inquiry.setCreatedAt(now);
        inquiry.setUpdatedAt(now);
        inquiry = inquiries.save(inquiry);

        ProductInquiryMessage message = addMessage(inquiry, buyer, InquirySenderType.BUYER, request.message());
        notifySeller(inquiry, message);
        return detail(inquiry);
    }

    @Transactional(readOnly = true)
    public List<InquirySummaryResponse> buyerList(Jwt jwt) {
        User buyer = currentUser(jwt);
        return inquiries.findByBuyerIdOrderByUpdatedAtDesc(buyer.getId()).stream().map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public InquiryDetailResponse buyerDetail(Jwt jwt, Long inquiryId) {
        User buyer = currentUser(jwt);
        return detail(inquiries.findByIdAndBuyerId(inquiryId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found.")));
    }

    @Transactional
    public InquiryDetailResponse buyerMessage(Jwt jwt, Long inquiryId, SendInquiryMessageRequest request) {
        User buyer = currentUser(jwt);
        ProductInquiry inquiry = inquiries.findByIdAndBuyerId(inquiryId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        ensureOpen(inquiry);
        ProductInquiryMessage message = addMessage(inquiry, buyer, InquirySenderType.BUYER, request.message());
        notifySeller(inquiry, message);
        inquiry.setStatus(InquiryStatus.OPEN);
        inquiry.setUpdatedAt(Instant.now());
        return detail(inquiries.save(inquiry));
    }

    @Transactional
    public InquiryDetailResponse buyerClose(Jwt jwt, Long inquiryId) {
        User buyer = currentUser(jwt);
        ProductInquiry inquiry = inquiries.findByIdAndBuyerId(inquiryId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        close(inquiry);
        return detail(inquiries.save(inquiry));
    }

    @Transactional(readOnly = true)
    public List<InquirySummaryResponse> sellerList(Jwt jwt, InquiryStatus status) {
        SellerProfile seller = currentSeller(jwt);
        List<ProductInquiry> rows = status == null
                ? inquiries.findBySellerIdOrderByUpdatedAtDesc(seller.getId())
                : inquiries.findBySellerIdAndStatusOrderByUpdatedAtDesc(seller.getId(), status);
        return rows.stream().map(this::summary).toList();
    }

    @Transactional(readOnly = true)
    public InquiryDetailResponse sellerDetail(Jwt jwt, Long inquiryId) {
        SellerProfile seller = currentSeller(jwt);
        return detail(inquiries.findByIdAndSellerId(inquiryId, seller.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found.")));
    }

    @Transactional
    public InquiryDetailResponse sellerMessage(Jwt jwt, Long inquiryId, SendInquiryMessageRequest request) {
        SellerProfile seller = currentSeller(jwt);
        ProductInquiry inquiry = inquiries.findByIdAndSellerId(inquiryId, seller.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        ensureOpen(inquiry);
        ProductInquiryMessage message = addMessage(inquiry, seller.getUser(), InquirySenderType.SELLER, request.message());
        notificationService.notifyUser(inquiry.getBuyer().getId(), NotificationType.INQUIRY, NotificationSeverity.INFO,
                "New seller response", seller.getBusinessName() + " responded to your inquiry about " + inquiry.getProduct().getName() + ".",
                "INQUIRY", inquiry.getId().toString(), "/buyer/inquiries/" + inquiry.getId(), null,
                "inquiry-message:" + message.getId() + ":buyer");
        inquiry.setStatus(InquiryStatus.RESPONDED);
        inquiry.setUpdatedAt(Instant.now());
        return detail(inquiries.save(inquiry));
    }

    @Transactional
    public InquiryDetailResponse sellerClose(Jwt jwt, Long inquiryId) {
        SellerProfile seller = currentSeller(jwt);
        ProductInquiry inquiry = inquiries.findByIdAndSellerId(inquiryId, seller.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found."));
        close(inquiry);
        return detail(inquiries.save(inquiry));
    }

    private void close(ProductInquiry inquiry) {
        inquiry.setStatus(InquiryStatus.CLOSED);
        Instant now = Instant.now();
        inquiry.setClosedAt(now);
        inquiry.setUpdatedAt(now);
    }

    private void ensureOpen(ProductInquiry inquiry) {
        if (inquiry.getStatus() == InquiryStatus.CLOSED) {
            throw new IllegalStateException("This inquiry is closed and cannot receive new messages.");
        }
    }

    private ProductInquiryMessage addMessage(ProductInquiry inquiry, User author, InquirySenderType senderType, String body) {
        ProductInquiryMessage message = new ProductInquiryMessage();
        message.setInquiry(inquiry);
        message.setAuthor(author);
        message.setSenderType(senderType);
        message.setMessageBody(body.trim());
        message.setCreatedAt(Instant.now());
        return messages.save(message);
    }

    private void notifySeller(ProductInquiry inquiry, ProductInquiryMessage message) {
        notificationService.notifyUser(inquiry.getSeller().getUser().getId(), NotificationType.INQUIRY, NotificationSeverity.INFO,
                "New buyer inquiry", "A buyer sent a message about " + inquiry.getProduct().getName() + ".",
                "INQUIRY", inquiry.getId().toString(), "/seller/inquiries/" + inquiry.getId(), null,
                "inquiry-message:" + message.getId() + ":seller");
    }

    private User currentUser(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Account not found."));
        if (user.getStatus() != UserStatus.ACTIVE) throw new IllegalStateException("Account is not active.");
        return user;
    }

    private SellerProfile currentSeller(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        SellerProfile seller = sellers.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        validateSeller(seller);
        return seller;
    }

    private void validateSeller(SellerProfile seller) {
        if (seller.getVerificationStatus() != VerificationStatus.VERIFIED || seller.getStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException("Seller is not currently available for inquiries.");
        }
    }

    private InquirySummaryResponse summary(ProductInquiry inquiry) {
        List<ProductInquiryMessage> thread = messages.findByInquiryIdOrderByCreatedAtAsc(inquiry.getId());
        String lastMessage = thread.isEmpty() ? "" : thread.get(thread.size() - 1).getMessageBody();
        return new InquirySummaryResponse(
                inquiry.getId(),
                inquiry.getProduct().getId(),
                inquiry.getProduct().getName(),
                inquiry.getProduct().getSlug(),
                image(inquiry.getProduct().getId()),
                inquiry.getSeller().getId(),
                inquiry.getSeller().getBusinessName(),
                fullName(inquiry.getBuyer()),
                inquiry.getStatus(),
                lastMessage,
                inquiry.getCreatedAt(),
                inquiry.getUpdatedAt()
        );
    }

    private InquiryDetailResponse detail(ProductInquiry inquiry) {
        List<InquiryMessageResponse> thread = messages.findByInquiryIdOrderByCreatedAtAsc(inquiry.getId()).stream()
                .map(message -> new InquiryMessageResponse(
                        message.getId(),
                        message.getSenderType(),
                        fullName(message.getAuthor()),
                        message.getMessageBody(),
                        message.getCreatedAt()
                ))
                .toList();
        return new InquiryDetailResponse(
                inquiry.getId(),
                inquiry.getProduct().getId(),
                inquiry.getProduct().getName(),
                inquiry.getProduct().getSlug(),
                image(inquiry.getProduct().getId()),
                inquiry.getSeller().getId(),
                inquiry.getSeller().getBusinessName(),
                fullName(inquiry.getBuyer()),
                inquiry.getBuyer().getEmail(),
                inquiry.getStatus(),
                inquiry.getCreatedAt(),
                inquiry.getUpdatedAt(),
                inquiry.getClosedAt(),
                thread
        );
    }

    private String image(Long productId) {
        return images.findByProductIdOrderByDisplayOrderAsc(productId).stream()
                .findFirst().map(ProductImage::getImageUrl).orElse(null);
    }

    private String fullName(User user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
