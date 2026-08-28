package com.example.backend.catalog.publicapi;

import com.example.backend.catalog.inventory.InventoryItem;
import com.example.backend.catalog.inventory.InventoryItemRepository;
import com.example.backend.catalog.inventory.ProductVariant;
import com.example.backend.catalog.inventory.ProductVariantAttributeRepository;
import com.example.backend.catalog.inventory.ProductVariantRepository;
import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductAttributeValueRepository;
import com.example.backend.catalog.product.ProductImage;
import com.example.backend.catalog.product.ProductImageRepository;
import com.example.backend.catalog.product.ProductRepository;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.catalog.publicapi.dto.PublicProductPageResponse;
import com.example.backend.catalog.publicapi.dto.PublicProductResponse;
import com.example.backend.catalog.publicapi.dto.PublicVariantResponse;
import com.example.backend.common.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicProductService {
    private final ProductRepository products;
    private final ProductImageRepository images;
    private final ProductAttributeValueRepository values;
    private final ProductVariantRepository variants;
    private final ProductVariantAttributeRepository variantAttributes;
    private final InventoryItemRepository inventory;
    private final String frontendBaseUrl;

    public PublicProductService(
            ProductRepository products,
            ProductImageRepository images,
            ProductAttributeValueRepository values,
            ProductVariantRepository variants,
            ProductVariantAttributeRepository variantAttributes,
            InventoryItemRepository inventory,
            @Value("${app.frontend-base-url:http://localhost:3000}") String frontendBaseUrl) {
        this.products = products;
        this.images = images;
        this.values = values;
        this.variants = variants;
        this.variantAttributes = variantAttributes;
        this.inventory = inventory;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public List<PublicProductResponse> list(String category) {
        List<Product> rows = category == null || category.isBlank()
                ? products.findByStatusOrderByCreatedAtDesc(ProductStatus.ACTIVE)
                : products.findByStatusAndCategorySlugOrderByCreatedAtDesc(ProductStatus.ACTIVE, category.trim());
        return rows.stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public PublicProductPageResponse page(
            String q,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStock,
            String sort,
            int page,
            int size) {
        validatePrices(minPrice, maxPrice);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 48);
        Page<Product> result = products.findAll(
                specification(q, category, minPrice, maxPrice, inStock),
                PageRequest.of(safePage, safeSize, sort(sort)));
        return new PublicProductPageResponse(
                result.getContent().stream().map(this::response).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast());
    }

    @Transactional(readOnly = true)
    public PublicProductResponse one(String slug) {
        Product product = products.findBySlugAndStatus(slug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        return response(product);
    }

    private Specification<Product> specification(
            String query,
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStock) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            var predicate = criteriaBuilder.equal(root.get("status"), ProductStatus.ACTIVE);
            if (category != null && !category.isBlank()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(root.get("category").get("slug"), category.trim()));
            }
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), term),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), term),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("seller").get("businessName")), term),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("category").get("name")), term)));
            }
            if (minPrice != null) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (inStock != null) {
                Subquery<Long> available = criteriaQuery.subquery(Long.class);
                var item = available.from(InventoryItem.class);
                available.select(item.get("id"));
                available.where(
                        criteriaBuilder.equal(item.get("variant").get("product").get("id"), root.get("id")),
                        criteriaBuilder.isTrue(item.get("variant").get("active")),
                        criteriaBuilder.greaterThan(
                                criteriaBuilder.diff(
                                        item.<Integer>get("onHandQuantity"),
                                        item.<Integer>get("reservedQuantity")),
                                0));
                predicate = criteriaBuilder.and(
                        predicate,
                        inStock ? criteriaBuilder.exists(available) : criteriaBuilder.not(criteriaBuilder.exists(available)));
            }
            return predicate;
        };
    }

    private Sort sort(String value) {
        return switch (value == null ? "newest" : value.trim().toLowerCase(Locale.ROOT)) {
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "name" -> Sort.by(Sort.Direction.ASC, "name");
            default -> throw new IllegalArgumentException("Unsupported catalogue sort option.");
        };
    }

    private void validatePrices(BigDecimal minPrice, BigDecimal maxPrice) {
        if ((minPrice != null && minPrice.signum() < 0) || (maxPrice != null && maxPrice.signum() < 0)) {
            throw new IllegalArgumentException("Price filters cannot be negative.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Minimum price cannot exceed maximum price.");
        }
    }

    private PublicProductResponse response(Product product) {
        List<String> productImages = images.findByProductIdOrderByDisplayOrderAsc(product.getId()).stream()
                .map(ProductImage::getImageUrl)
                .toList();
        Map<String, String> attributes = new LinkedHashMap<>();
        for (var value : values.findByProductId(product.getId())) {
            attributes.put(value.getDefinition().getKey(), value.getValue());
        }
        List<PublicVariantResponse> publicVariants = new ArrayList<>();
        int total = 0;
        for (ProductVariant variant : variants.findByProductIdOrderByIdAsc(product.getId())) {
            if (!variant.isActive()) continue;
            InventoryItem item = inventory.findByVariantId(variant.getId()).orElse(null);
            if (item == null || item.availableQuantity() <= 0) continue;
            Map<String, String> attributesByVariant = new LinkedHashMap<>();
            for (var attribute : variantAttributes.findByVariantId(variant.getId())) {
                attributesByVariant.put(attribute.getKey(), attribute.getValue());
            }
            BigDecimal effectivePrice = variant.getPriceOverride() == null
                    ? product.getPrice()
                    : variant.getPriceOverride();
            publicVariants.add(new PublicVariantResponse(
                    variant.getId(),
                    variant.getSku(),
                    variant.getName(),
                    effectivePrice,
                    item.availableQuantity(),
                    attributesByVariant));
            total += item.availableQuantity();
        }
        return new PublicProductResponse(
                product.getId(),
                product.getSeller().getBusinessName(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getAgentCommission(),
                product.getFulfillmentType(),
                productImages,
                attributes,
                publicVariants,
                total,
                product.getPublishedAt(),
                frontendBaseUrl + "/products/" + product.getSlug());
    }
}
