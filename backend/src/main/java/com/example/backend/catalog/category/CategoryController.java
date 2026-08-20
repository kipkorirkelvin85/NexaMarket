package com.example.backend.catalog.category;
import com.example.backend.catalog.category.dto.*; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.Valid; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController public class CategoryController { private final CategoryService service; public CategoryController(CategoryService service){this.service=service;}
 @GetMapping("/api/v1/catalog/categories") public List<CategoryResponse> list(){return service.publicCategories();}
 @GetMapping("/api/v1/catalog/categories/{slug}") public CategoryResponse get(@PathVariable String slug){return service.bySlug(slug);}
 @PostMapping("/api/v1/admin/catalog/categories") @PreAuthorize("hasRole('ADMIN')") @ResponseStatus(HttpStatus.CREATED) public CategoryResponse create(@Valid @RequestBody CreateCategoryRequest r,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return service.create(r,jwt,request);}
 @PostMapping("/api/v1/admin/catalog/categories/{id}/attributes") @PreAuthorize("hasRole('ADMIN')") public CategoryResponse addAttribute(@PathVariable Long id,@Valid @RequestBody CreateAttributeRequest r,@AuthenticationPrincipal Jwt jwt,HttpServletRequest request){return service.addAttribute(id,r,jwt,request);}
}
