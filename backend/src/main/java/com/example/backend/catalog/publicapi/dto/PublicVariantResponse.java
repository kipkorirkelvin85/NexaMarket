package com.example.backend.catalog.publicapi.dto;
import java.math.BigDecimal; import java.util.Map;
public record PublicVariantResponse(Long id,String sku,String name,BigDecimal price,int availableQuantity,Map<String,String> attributes){}
