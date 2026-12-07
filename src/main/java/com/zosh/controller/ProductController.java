
package com.zosh.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.exception.ProductException;
import com.zosh.model.Product;
import com.zosh.request.CreateProductRequest;
import com.zosh.request.UpdateProductRequest;
import com.zosh.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductController {

	@Autowired
	private ProductService productService;

	// Get all products with filters
	@GetMapping
	public ResponseEntity<Page<Product>> getAllProducts(@RequestParam(required = false) String category,
			@RequestParam(required = false) String topCategory,
			@RequestParam(required = false) List<String> colors, @RequestParam(required = false) List<String> sizes,
			@RequestParam(required = false) Integer minPrice, @RequestParam(required = false) Integer maxPrice,
			@RequestParam(required = false) Integer minDiscount, @RequestParam(required = false) String sort,
			@RequestParam(required = false) String stock, @RequestParam(defaultValue = "0") Integer pageNumber,
			@RequestParam(defaultValue = "10") Integer pageSize) {

		Page<Product> products = productService.getAllProduct(category, topCategory, colors, sizes, minPrice, maxPrice,
				minDiscount, sort, stock, pageNumber, pageSize);

		return ResponseEntity.ok(products);
	}

	// Get product by ID
	@GetMapping("/{productId}")
	public ResponseEntity<Product> getProductById(@PathVariable Long productId) throws ProductException {

		Product product = productService.findProductById(productId);

		return ResponseEntity.ok(product);
	}

	// Get products by category
	@GetMapping("/category/{category}")
	public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {

		List<Product> products = productService.findProductByCategory(category);

		return ResponseEntity.ok(products);
	}

	// Search suggestions (autocomplete)
	@GetMapping("/search/suggestions")
	public ResponseEntity<List<String>> getSearchSuggestions(@RequestParam String query) {
		List<String> suggestions = productService.getSearchSuggestions(query);
		return ResponseEntity.ok(suggestions);
	}

	// Search products
	@GetMapping("/search")
	public ResponseEntity<Page<Product>> searchProducts(@RequestParam String query,
			@RequestParam(required = false) String sort,
			@RequestParam(defaultValue = "0") Integer pageNumber,
			@RequestParam(defaultValue = "20") Integer pageSize) {
		Page<Product> products = productService.searchProducts(query, sort, pageNumber, pageSize);
		return ResponseEntity.ok(products);
	}

	// Create product - Admin only
	@PreAuthorize("hasRole('ADMIN')")
	@PostMapping
	public ResponseEntity<Product> createProduct(@Valid @RequestBody CreateProductRequest request) {

		Product product = productService.createProduct(request);

		return ResponseEntity.ok(product);
	}

	// Update product - Admin only
	@PreAuthorize("hasRole('ADMIN')")
	@PutMapping("/{productId}")
	public ResponseEntity<Product> updateProduct(
	        @PathVariable Long productId,
	        @Valid @RequestBody UpdateProductRequest request) throws ProductException {

	    Product product = productService.updateProduct(productId, request);

		return ResponseEntity.ok(product);
	}

	// Delete product - Admin only
	@PreAuthorize("hasRole('ADMIN')")
	@DeleteMapping("/{productId}")
	public ResponseEntity<String> deleteProduct(@PathVariable Long productId) throws ProductException {

		String message = productService.deleteProduct(productId);

		return ResponseEntity.ok(message);
	}
}
