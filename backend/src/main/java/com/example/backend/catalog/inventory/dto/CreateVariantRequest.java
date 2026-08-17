package com.example.backend.catalog.inventory.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.util.Map;
public record CreateVariantRequest(@NotBlank @Size(max=160) String name,@Size(max=120) String sku,@DecimalMin("0.01") BigDecimal priceOverride,@Min(0) int initialStock,Map<String,String> attributes){}
