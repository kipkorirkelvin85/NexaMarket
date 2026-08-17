package com.example.backend.catalog.category.dto;
import jakarta.validation.constraints.*;
public record CreateCategoryRequest(Long parentId,@NotBlank @Size(max=120) String name,@NotBlank @Pattern(regexp="^[a-z0-9]+(?:-[a-z0-9]+)*$") String slug,@Size(max=500) String description,Integer displayOrder){}
