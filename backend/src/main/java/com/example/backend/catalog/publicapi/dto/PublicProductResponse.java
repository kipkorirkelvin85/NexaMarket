package com.example.backend.catalog.publicapi.dto;
import com.example.backend.catalog.common.FulfillmentType; import java.math.BigDecimal; import java.time.Instant; import java.util.*;
public record PublicProductResponse(Long id,String sellerName,String categoryName,String categorySlug,String name,String slug,String description,BigDecimal price,BigDecimal agentCommission,FulfillmentType fulfillmentType,List<String> imageUrls,Map<String,String> attributes,List<PublicVariantResponse> variants,int availableQuantity,Instant publishedAt,String shareUrl){}
