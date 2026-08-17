package com.example.backend.catalog.category;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface CategoryRepository extends JpaRepository<Category,Long>{ Optional<Category> findBySlug(String slug); boolean existsBySlug(String slug); List<Category> findAllByActiveTrueOrderByDisplayOrderAscNameAsc(); }
