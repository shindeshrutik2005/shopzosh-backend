
package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.zosh.exception.ProductException;
import com.zosh.model.Product;
import com.zosh.model.Review;
import com.zosh.model.User;
import com.zosh.repository.RaviewRepository;
import com.zosh.request.ReviewRequest;
import com.zosh.service.ProductService;
import com.zosh.service.ReviewService;

@Service
public class ReviewServiceImplementation implements ReviewService {

	@Autowired
    private  RaviewRepository raviewRepository;
	
	@Autowired
    private  ProductService productService;


    @Override
    public Review createReive(
            ReviewRequest req,
            User user) throws ProductException {

        Product product = productService.findProductById(req.getProductId());

        Review review = new Review();
        review.setProduct(product);
        review.setUser(user);
        review.setReview(req.getReview());
        review.setCreatedAt(LocalDateTime.now());

        return raviewRepository.save(review);
    }

    @Override
    public List<Review> getAllReview(Long productId) {

        return raviewRepository.getAllProductsReview(productId);
    }
}
