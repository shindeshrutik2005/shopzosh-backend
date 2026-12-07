package com.zosh.service;

import java.util.List;

import org.springframework.data.domain.Page;

import com.zosh.exception.ProductException;
import com.zosh.model.Product;
import com.zosh.request.CreateProductRequest;
import com.zosh.request.UpdateProductRequest;

public interface ProductService {

    public Product createProduct(CreateProductRequest req);

    public String deleteProduct(Long productId) throws ProductException;

    public Product updateProduct(Long productId, UpdateProductRequest req)
            throws ProductException;
    
    public Product findProductById(Long id) throws ProductException;

    public List<Product> findProductByCategory(String category);

    public Page<Product> getAllProduct(
            String category,
            List<String> colors,
            List<String> sizes,
            Integer minPrice,
            Integer maxPrice,
            Integer minDiscount,
            String sort,
            String stock,
            Integer pageNumber,
            Integer pageSize
    );

    public Page<Product> getAllProduct(
            String category,
            String topCategory,
            List<String> colors,
            List<String> sizes,
            Integer minPrice,
            Integer maxPrice,
            Integer minDiscount,
            String sort,
            String stock,
            Integer pageNumber,
            Integer pageSize
    );

    public List<String> getSearchSuggestions(String query);

    public Page<Product> searchProducts(String query, String sort, Integer pageNumber, Integer pageSize);
}