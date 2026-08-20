package com.example.backend.catalog.governance.dto;

import com.example.backend.catalog.category.AttributeType;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.catalog.governance.ProductModerationReason;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.trustsafety.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ProductGovernanceDtos {
    private ProductGovernanceDtos() {}

    public record GovernanceSummary(long totalProducts,long activeProducts,long suspendedProducts,long reportedProducts,long requiringReview) {}
    public record ProductPage(List<ProductRow> content,int page,int size,long totalElements,int totalPages) {}
    public record ProductRow(Long id,String name,String slug,Long sellerId,String sellerName,Long categoryId,String categoryName,
        BigDecimal price,int availableStock,FulfillmentType fulfillmentType,ProductStatus status,long reportCount,long openRiskCaseCount,
        Instant createdAt,Instant updatedAt) {}
    public record SellerContext(Long id,String businessName,VerificationStatus verificationStatus,ProfileStatus status,
        String country,String city,String businessPhone,Instant createdAt) {}
    public record InventoryVariant(Long id,String sku,String name,boolean active,int onHand,int reserved,int available,int sold,BigDecimal priceOverride) {}
    public record TrustSafetyReport(Long id,String reportNumber,String reason,String status,Long caseId,String caseNumber,Instant createdAt) {}
    public record TrustSafetyCase(Long id,String caseNumber,RiskSeverity severity,RiskCaseStatus status,RiskDomain domain,String summary,long uniqueReporters) {}
    public record ModerationHistory(Long id,String action,ProductStatus previousStatus,ProductStatus newStatus,
        ProductModerationReason reasonCode,String adminEmail,String adminNote,Instant createdAt) {}
    public record ProductDetail(Long id,String name,String slug,String description,ProductStatus status,ProductStatus previousStatus,
        ProductModerationReason moderationReason,String sellerSafeMessage,Instant suspendedAt,Instant createdAt,Instant updatedAt,
        SellerContext seller,Long categoryId,String categoryName,Long parentCategoryId,String parentCategoryName,
        BigDecimal price,BigDecimal agentCommission,FulfillmentType fulfillmentType,List<String> imageUrls,
        int totalOnHand,int totalReserved,int totalAvailable,int totalSold,List<InventoryVariant> variants,
        java.util.Map<String,String> attributes,long reportCount,long uniqueReporters,List<TrustSafetyReport> reports,
        List<TrustSafetyCase> riskCases,List<ModerationHistory> moderationHistory) {}
    public record SuspendRequest(@NotNull ProductModerationReason reasonCode,@Size(max=4000) String note) {}
    public record RestoreRequest(@NotBlank @Size(min=10,max=4000) String note) {}

    public record CategoryPage(List<CategoryGovernance> content,int page,int size,long totalElements,int totalPages) {}
    public record CategoryGovernance(Long id,Long parentId,String name,String slug,String description,int displayOrder,boolean active,
        long productCount,List<AttributeGovernance> attributes) {}
    public record AttributeGovernance(Long id,String key,String label,AttributeType type,boolean required,boolean filterable,
        boolean active,String optionsJson,int displayOrder) {}
    public record CategoryMutation(@NotBlank @Size(max=120) String name,@NotBlank @Pattern(regexp="^[a-z0-9]+(?:-[a-z0-9]+)*$") @Size(max=140) String slug,
        @Size(max=500) String description,Long parentId,Integer displayOrder,boolean active) {}
    public record CategoryStatusRequest(boolean active,@NotBlank @Size(min=10,max=1000) String note) {}
    public record AttributeMutation(@NotBlank @Pattern(regexp="^[a-z][a-z0-9_]*$") String key,@NotBlank @Size(max=120) String label,
        @NotNull AttributeType type,boolean required,boolean filterable,boolean active,String optionsJson,Integer displayOrder) {}
    public record AttributeStatusRequest(boolean active,@NotBlank @Size(min=10,max=1000) String note) {}
}
