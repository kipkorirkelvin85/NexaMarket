package com.example.backend.catalog.category.dto;
import com.example.backend.catalog.category.*; import java.util.List;
public record CategoryResponse(Long id,Long parentId,String name,String slug,String description,int displayOrder,boolean active,List<AttributeResponse> attributes){ public record AttributeResponse(Long id,String key,String label,AttributeType type,boolean required,boolean filterable,boolean active,String optionsJson,int displayOrder){} }
