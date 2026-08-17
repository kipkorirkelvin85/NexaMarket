package com.example.backend.catalog.product.dto;
import com.example.backend.catalog.common.FulfillmentType; import com.example.backend.catalog.product.ProductStatus; import java.math.BigDecimal; import java.time.Instant; import java.util.*;
public record ProductResponse(Long id,Long sellerId,String sellerName,Long categoryId,String categoryName,String name,String slug,String description,BigDecimal price,BigDecimal agentCommission,FulfillmentType fulfillmentType,ProductStatus status,List<String> imageUrls,Map<String,String> attributes,Instant createdAt,Instant updatedAt){}
