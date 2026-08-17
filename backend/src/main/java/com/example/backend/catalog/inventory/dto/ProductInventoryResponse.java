package com.example.backend.catalog.inventory.dto;
import com.example.backend.catalog.product.ProductStatus; import java.util.List;
public record ProductInventoryResponse(Long productId,ProductStatus status,int totalOnHand,int totalReserved,int totalAvailable,int totalSold,List<VariantResponse> variants){}
