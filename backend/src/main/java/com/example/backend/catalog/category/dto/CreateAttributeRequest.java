package com.example.backend.catalog.category.dto;
import com.example.backend.catalog.category.AttributeType; import jakarta.validation.constraints.*;
public record CreateAttributeRequest(@NotBlank @Pattern(regexp="^[a-z][a-z0-9_]*$") String key,@NotBlank String label,@NotNull AttributeType type,boolean required,boolean filterable,String optionsJson,Integer displayOrder){}
