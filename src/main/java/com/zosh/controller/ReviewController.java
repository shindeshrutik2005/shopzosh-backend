
package com.zosh.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.zosh.exception.ProductException;
import com.zosh.exception.UserException;
import com.zosh.model.Review;
import com.zosh.model.User;
import com.zosh.request.ReviewRequest;
import com.zosh.response.ReviewItemDTO;
import com.zosh.service.ReviewService;
import com.zosh.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserService userService;

    public ReviewController(
            ReviewService reviewService,
            UserService userService) {

        this.reviewService = reviewService;
        this.userService = userService;
    }

    // Create review
    @PostMapping
    public ResponseEntity<ReviewItemDTO> createReview(
            @Valid @RequestBody ReviewRequest request,
            @RequestHeader("Authorization") String jwt)
            throws UserException, ProductException {

        User user = userService.findUserProfileByJwt(jwt);

        Review review = reviewService.createReive(request, user);

        ReviewItemDTO dto = toDto(review);
        return ResponseEntity.ok(dto);
    }

    // Get all reviews of a product (with user info)
    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ReviewItemDTO>> getProductReviews(
            @PathVariable Long productId) {

        List<Review> reviews =
                reviewService.getAllReview(productId);

        List<ReviewItemDTO> dtos = reviews.stream()
                .map(this::toDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    private ReviewItemDTO toDto(Review review) {
        ReviewItemDTO dto = new ReviewItemDTO();
        dto.setId(review.getId());
        dto.setReviewText(review.getReview());
        dto.setCreatedAt(review.getCreatedAt());
        if (review.getUser() != null) {
            dto.setUserId(review.getUser().getId());
            dto.setUserName(buildUserName(review.getUser()));
        }
        return dto;
    }

    private String buildUserName(User user) {
        String firstName = user.getFirstName() != null ? user.getFirstName() : "";
        String lastName = user.getLastName() != null ? user.getLastName() : "";
        String fullName = (firstName + " " + lastName).trim();
        return fullName.isBlank() ? "Customer" : fullName;
    }
}
