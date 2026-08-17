package com.example.backend.catalog.product;
import com.example.backend.catalog.product.dto.*; import jakarta.validation.Valid; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/v1/seller/products") @PreAuthorize("hasRole('SELLER')") public class ProductController { private final ProductService service; private final ProductLifecycleService lifecycle; public ProductController(ProductService service,ProductLifecycleService lifecycle){this.service=service;this.lifecycle=lifecycle;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CreateProductRequest r){return service.create(jwt,r);}
 @PutMapping("/{id}") public ProductResponse update(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody UpdateProductRequest r){return service.update(jwt,id,r);}
 @GetMapping public List<ProductResponse> mine(@AuthenticationPrincipal Jwt jwt){return service.mine(jwt);}
 @GetMapping("/{id}") public ProductResponse one(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.mineOne(jwt,id);}
 @PostMapping("/{id}/publish") public ProductStatusResponse publish(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return new ProductStatusResponse(id,lifecycle.publish(jwt,id));}
 @PostMapping("/{id}/unpublish") public ProductStatusResponse unpublish(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return new ProductStatusResponse(id,lifecycle.unpublish(jwt,id));}
 @PostMapping("/{id}/archive") public ProductStatusResponse archive(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return new ProductStatusResponse(id,lifecycle.archive(jwt,id));}
}
