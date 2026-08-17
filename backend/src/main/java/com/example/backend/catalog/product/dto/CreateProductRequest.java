package com.example.backend.catalog.product.dto;
import com.example.backend.catalog.common.FulfillmentType; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.util.*;
public record CreateProductRequest(@NotNull Long categoryId,@NotBlank @Size(max=180) String name,@NotBlank @Size(max=10000) String description,@NotNull @DecimalMin("0.01") BigDecimal price,@NotNull @DecimalMin("0.00") BigDecimal agentCommission,@NotNull FulfillmentType fulfillmentType,List<@Size(max=1000) String> imageUrls,Map<String,String> attributes){}
