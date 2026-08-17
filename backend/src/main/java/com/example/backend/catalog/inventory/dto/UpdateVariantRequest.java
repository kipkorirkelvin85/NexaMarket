package com.example.backend.catalog.inventory.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.util.Map;
public record UpdateVariantRequest(@NotBlank @Size(max=160) String name,@DecimalMin("0.01") BigDecimal priceOverride,boolean active,Map<String,String> attributes){}
