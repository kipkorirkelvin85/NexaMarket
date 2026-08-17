package com.example.backend.catalog.product.dto;
import com.example.backend.catalog.product.ProductStatus;
public record ProductStatusResponse(Long productId,ProductStatus status){}
