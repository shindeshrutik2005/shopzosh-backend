
package com.zosh.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.zosh.exception.CategoryException;
import com.zosh.model.Category;
import com.zosh.repository.CategoryRepository;
import com.zosh.repository.ProductsRepository;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final ProductsRepository productsRepository;

    public CategoryController(CategoryRepository categoryRepository,
                              ProductsRepository productsRepository) {
        this.categoryRepository = categoryRepository;
        this.productsRepository = productsRepository;
    }

    // Get all categories
    @GetMapping
    public ResponseEntity<List<Category>> getAllCategories() {

        List<Category> categories = categoryRepository.findAll();

        return ResponseEntity.ok(categories);
    }

    // Get category by ID
    @GetMapping("/{categoryId}")
    public ResponseEntity<Category> getCategoryById(
            @PathVariable Long categoryId) {

        Optional<Category> category =
                categoryRepository.findById(categoryId);

        return category.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Create category - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<Category> createCategory(
            @RequestBody Category category) throws CategoryException {

        if (category.getName() == null || category.getName().trim().isEmpty()) {
            throw new CategoryException("Category name is required");
        }

        category.setName(category.getName().trim());

        if (category.getParentCategory() != null && category.getParentCategory().getId() != null) {
            Category parent = categoryRepository.findById(category.getParentCategory().getId())
                    .orElseThrow(() -> new CategoryException("Parent category not found"));
            category.setParentCategory(parent);
            category.setLevel(parent.getLevel() + 1);
        } else {
            category.setParentCategory(null);
            category.setLevel(1);
        }

        Category saved = categoryRepository.save(category);
        return ResponseEntity.ok(saved);
    }

    // Update category - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{categoryId}")
    public ResponseEntity<Category> updateCategory(
            @PathVariable Long categoryId,
            @RequestBody Category categoryUpdate) throws CategoryException {

        Category existing = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryException("Category not found with id: " + categoryId));

        if (categoryUpdate.getName() != null && !categoryUpdate.getName().trim().isEmpty()) {
            existing.setName(categoryUpdate.getName().trim());
        }

        if (categoryUpdate.getParentCategory() != null && categoryUpdate.getParentCategory().getId() != null) {
            Category parent = categoryRepository.findById(categoryUpdate.getParentCategory().getId())
                    .orElseThrow(() -> new CategoryException("Parent category not found"));
            existing.setParentCategory(parent);
            existing.setLevel(parent.getLevel() + 1);
        } else {
            existing.setParentCategory(null);
            existing.setLevel(1);
        }

        Category saved = categoryRepository.save(existing);
        return ResponseEntity.ok(saved);
    }

    // Delete category - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{categoryId}")
    public ResponseEntity<String> deleteCategory(
            @PathVariable Long categoryId) throws CategoryException {

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryException("Category not found with id: " + categoryId));

        // Prevent deletion if category has child categories
        List<Category> children = categoryRepository.findAll().stream()
                .filter(c -> c.getParentCategory() != null
                        && c.getParentCategory().getId().equals(categoryId))
                .toList();

        if (!children.isEmpty()) {
            throw new CategoryException("Cannot delete category with sub-categories. Remove sub-categories first.");
        }

        // Prevent deletion if category has products
        Long productCount = productsRepository.countByCategoryId(categoryId);
        if (productCount != null && productCount > 0) {
            throw new CategoryException("Cannot delete category with " + productCount + " products. Remove products first.");
        }

        categoryRepository.delete(category);
        return ResponseEntity.ok("Category deleted successfully");
    }
}
