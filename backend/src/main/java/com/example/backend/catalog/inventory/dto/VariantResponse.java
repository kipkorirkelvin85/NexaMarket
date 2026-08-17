package com.example.backend.catalog.inventory.dto;
import java.math.BigDecimal; import java.util.Map;
public record VariantResponse(Long id,String sku,String name,BigDecimal priceOverride,boolean active,int onHandQuantity,int reservedQuantity,int availableQuantity,int soldQuantity,Map<String,String> attributes){}
