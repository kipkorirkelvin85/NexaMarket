package com.example.backend.catalog.inventory;
import com.example.backend.catalog.inventory.dto.*; import jakarta.validation.Valid; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/seller/products/{productId}") @PreAuthorize("hasRole('SELLER')")
public class InventoryController { private final InventoryService service; public InventoryController(InventoryService service){this.service=service;}
 @PostMapping("/variants") @ResponseStatus(HttpStatus.CREATED) public VariantResponse create(@AuthenticationPrincipal Jwt jwt,@PathVariable Long productId,@Valid @RequestBody CreateVariantRequest r){return service.createVariant(jwt,productId,r);}
 @PutMapping("/variants/{variantId}") public VariantResponse update(@AuthenticationPrincipal Jwt jwt,@PathVariable Long productId,@PathVariable Long variantId,@Valid @RequestBody UpdateVariantRequest r){return service.updateVariant(jwt,productId,variantId,r);}
 @PostMapping("/variants/{variantId}/stock-adjustments") public VariantResponse adjust(@AuthenticationPrincipal Jwt jwt,@PathVariable Long productId,@PathVariable Long variantId,@Valid @RequestBody AdjustStockRequest r){return service.adjustStock(jwt,productId,variantId,r);}
 @GetMapping("/inventory") public ProductInventoryResponse inventory(@AuthenticationPrincipal Jwt jwt,@PathVariable Long productId){return service.productInventory(jwt,productId);}
 @GetMapping("/variants/{variantId}/movements") public java.util.List<InventoryMovementResponse> movements(@AuthenticationPrincipal Jwt jwt,@PathVariable Long productId,@PathVariable Long variantId){return service.movementHistory(jwt,productId,variantId);}
}
