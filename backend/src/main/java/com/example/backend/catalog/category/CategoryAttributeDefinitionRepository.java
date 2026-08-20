package com.example.backend.catalog.category;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface CategoryAttributeDefinitionRepository extends JpaRepository<CategoryAttributeDefinition,Long>{ List<CategoryAttributeDefinition> findByCategoryIdOrderByDisplayOrderAsc(Long categoryId); List<CategoryAttributeDefinition> findByCategoryIdAndActiveTrueOrderByDisplayOrderAsc(Long categoryId); Optional<CategoryAttributeDefinition> findByIdAndCategoryId(Long id,Long categoryId); }
