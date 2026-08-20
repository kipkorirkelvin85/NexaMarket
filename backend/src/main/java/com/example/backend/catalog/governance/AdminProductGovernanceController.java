package com.example.backend.catalog.governance;

import com.example.backend.catalog.governance.dto.ProductGovernanceDtos.*;
import com.example.backend.catalog.product.ProductStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductGovernanceController {
    private final ProductGovernanceService products;private final CategoryGovernanceService categories;
    public AdminProductGovernanceController(ProductGovernanceService products,CategoryGovernanceService categories){this.products=products;this.categories=categories;}
    @GetMapping("/summary") public GovernanceSummary summary(){return products.summary();}
    @GetMapping public ProductPage list(@RequestParam(required=false) String search,@RequestParam(required=false) ProductStatus status,@RequestParam(required=false) Long sellerId,@RequestParam(required=false) Long categoryId,@RequestParam(required=false) String fulfillmentType,@RequestParam(required=false) String stockState,@RequestParam(required=false) Boolean reported,@RequestParam(required=false) Boolean activeCase,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return products.list(search,status,sellerId,categoryId,fulfillmentType,stockState,reported,activeCase,page,size);}
    @GetMapping("/{id}") public ProductDetail detail(@PathVariable Long id){return products.detail(id);}
    @PatchMapping("/{id}/suspend") public ProductDetail suspend(@PathVariable Long id,@Valid @RequestBody SuspendRequest body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return products.suspend(id,body,jwt,request);}
    @PatchMapping("/{id}/restore") public ProductDetail restore(@PathVariable Long id,@Valid @RequestBody RestoreRequest body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return products.restore(id,body,jwt,request);}

    @GetMapping("/categories") public CategoryPage categories(@RequestParam(required=false) String search,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return categories.list(search,page,size);}
    @PostMapping("/categories") public CategoryGovernance createCategory(@Valid @RequestBody CategoryMutation body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.create(body,jwt,request);}
    @PutMapping("/categories/{id}") public CategoryGovernance updateCategory(@PathVariable Long id,@Valid @RequestBody CategoryMutation body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.update(id,body,jwt,request);}
    @PatchMapping("/categories/{id}/status") public CategoryGovernance categoryStatus(@PathVariable Long id,@Valid @RequestBody CategoryStatusRequest body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.status(id,body,jwt,request);}
    @PostMapping("/categories/{id}/attributes") public CategoryGovernance addAttribute(@PathVariable Long id,@Valid @RequestBody AttributeMutation body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.addAttribute(id,body,jwt,request);}
    @PutMapping("/categories/{categoryId}/attributes/{attributeId}") public CategoryGovernance updateAttribute(@PathVariable Long categoryId,@PathVariable Long attributeId,@Valid @RequestBody AttributeMutation body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.updateAttribute(categoryId,attributeId,body,jwt,request);}
    @PatchMapping("/categories/{categoryId}/attributes/{attributeId}/status") public CategoryGovernance attributeStatus(@PathVariable Long categoryId,@PathVariable Long attributeId,@Valid @RequestBody AttributeStatusRequest body,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return categories.attributeStatus(categoryId,attributeId,body,jwt,request);}
}
