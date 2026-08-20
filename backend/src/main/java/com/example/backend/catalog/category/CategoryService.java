package com.example.backend.catalog.category;

import com.example.backend.catalog.category.dto.*;
import com.example.backend.audit.AdminAuditService;
import com.example.backend.common.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final CategoryAttributeDefinitionRepository attributes;
    private final AdminAuditService audit;
    public CategoryService(CategoryRepository categories,CategoryAttributeDefinitionRepository attributes,AdminAuditService audit){this.categories=categories;this.attributes=attributes;this.audit=audit;}

    @Transactional(readOnly=true) public List<CategoryResponse> publicCategories(){return categories.findAllByActiveTrueOrderByDisplayOrderAscNameAsc().stream().map(c->response(c,true)).toList();}
    @Transactional(readOnly=true) public CategoryResponse bySlug(String slug){return response(categories.findBySlugAndActiveTrue(slug).orElseThrow(()->new ResourceNotFoundException("Category not found.")),true);}
    @Transactional public CategoryResponse create(CreateCategoryRequest r,Jwt jwt,HttpServletRequest http){if(categories.existsBySlug(r.slug()))throw new IllegalArgumentException("Category slug already exists.");Category c=new Category();if(r.parentId()!=null)c.setParent(categories.findById(r.parentId()).orElseThrow(()->new ResourceNotFoundException("Parent category not found.")));c.setName(r.name().trim());c.setSlug(r.slug().trim());c.setDescription(r.description());c.setDisplayOrder(r.displayOrder()==null?0:r.displayOrder());c=categories.save(c);audit.record(jwt,http,"PRODUCT_CATEGORY_CREATE","CATEGORY",c.getId(),null,java.util.Map.of("name",c.getName(),"slug",c.getSlug()),null);return response(c,false);}
    @Transactional public CategoryResponse addAttribute(Long categoryId,CreateAttributeRequest r,Jwt jwt,HttpServletRequest http){Category c=categories.findById(categoryId).orElseThrow(()->new ResourceNotFoundException("Category not found."));CategoryAttributeDefinition d=new CategoryAttributeDefinition();d.setCategory(c);d.setKey(r.key());d.setLabel(r.label());d.setType(r.type());d.setRequired(r.required());d.setFilterable(r.filterable());d.setActive(true);d.setOptionsJson(r.optionsJson());d.setDisplayOrder(r.displayOrder()==null?0:r.displayOrder());attributes.save(d);audit.record(jwt,http,"ATTRIBUTE_CREATE","CATEGORY_ATTRIBUTE",d.getId(),null,java.util.Map.of("categoryId",categoryId,"key",d.getKey()),null);return response(c,false);}

    private CategoryResponse response(Category c,boolean activeOnly){var definitions=activeOnly?attributes.findByCategoryIdAndActiveTrueOrderByDisplayOrderAsc(c.getId()):attributes.findByCategoryIdOrderByDisplayOrderAsc(c.getId());var rows=definitions.stream().map(d->new CategoryResponse.AttributeResponse(d.getId(),d.getKey(),d.getLabel(),d.getType(),d.isRequired(),d.isFilterable(),d.isActive(),d.getOptionsJson(),d.getDisplayOrder())).toList();return new CategoryResponse(c.getId(),c.getParent()==null?null:c.getParent().getId(),c.getName(),c.getSlug(),c.getDescription(),c.getDisplayOrder(),c.isActive(),rows);}
}
