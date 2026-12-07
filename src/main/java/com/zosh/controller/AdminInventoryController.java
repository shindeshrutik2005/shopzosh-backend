package com.zosh.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.exception.ProductException;
import com.zosh.model.Product;
import com.zosh.request.StockUpdateRequest;
import com.zosh.response.InventoryItemResponse;
import com.zosh.repository.ProductsRepository;
import com.zosh.service.ProductService;

@RestController
@RequestMapping("/api/admin/inventory")
public class AdminInventoryController {

    private final ProductsRepository productsRepository;
    private final ProductService productService;

    public AdminInventoryController(ProductsRepository productsRepository,
                                    ProductService productService) {
        this.productsRepository = productsRepository;
        this.productService = productService;
    }

    // Get all inventory items - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<InventoryItemResponse>> getAllInventory() {

        List<Product> allProducts = productsRepository.findAll();

        List<InventoryItemResponse> inventory = allProducts.stream()
                .map(InventoryItemResponse::new)
                .collect(Collectors.toList());

        return ResponseEntity.ok(inventory);
    }

    // Get low stock items - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryItemResponse>> getLowStockInventory() {

        List<Product> allProducts = productsRepository.findAll();

        List<InventoryItemResponse> lowStock = allProducts.stream()
                .map(InventoryItemResponse::new)
                .filter(InventoryItemResponse::getLowStock)
                .collect(Collectors.toList());

        return ResponseEntity.ok(lowStock);
    }

    // Update stock for a product size - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{productId}/stock")
    public ResponseEntity<Product> updateStock(
            @PathVariable Long productId,
            @RequestBody StockUpdateRequest request) throws ProductException {

        Product product = productService.findProductById(productId);

        if (request.getQuantity() == null || request.getQuantity() < 0) {
            throw new ProductException("Quantity must be zero or positive");
        }

        boolean sizeFound = false;
        if (product.getSize() != null) {
            com.zosh.model.Size sizeToUpdate = null;
            for (com.zosh.model.Size size : product.getSize()) {
                if (request.getSizeName() != null
                        && request.getSizeName().equalsIgnoreCase(size.getName())) {
                    sizeToUpdate = size;
                    break;
                }
            }

            if (sizeToUpdate != null) {
                product.getSize().remove(sizeToUpdate);
                com.zosh.model.Size updatedSize = new com.zosh.model.Size(request.getSizeName(), request.getQuantity());
                product.getSize().add(updatedSize);
                sizeFound = true;
            }
        }

        if (!sizeFound && request.getSizeName() != null) {
            throw new ProductException("Size '" + request.getSizeName() + "' not found for this product");
        }

        // Also update the top-level quantity field if no size-specific update
        if (request.getSizeName() == null) {
            product.setQuantity(request.getQuantity());
        }

        productsRepository.save(product);
        return ResponseEntity.ok(product);
    }
}
