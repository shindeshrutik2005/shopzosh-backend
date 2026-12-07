
package com.zosh.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.zosh.exception.ProductException;
import com.zosh.exception.UserException;
import com.zosh.model.User;
import com.zosh.request.RatingRequest;
import com.zosh.response.ProductRatingStatsDTO;
import com.zosh.response.RatingItemDTO;
import com.zosh.response.ReviewItemDTO;
import com.zosh.service.RatingService;
import com.zosh.service.ReviewService;
import com.zosh.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ratings")
public class RatingController {

    private final RatingService ratingService;
    private final UserService userService;

    public RatingController(
            RatingService ratingService,
            UserService userService) {

        this.ratingService = ratingService;
        this.userService = userService;
    }

    // Create rating
    @PostMapping
    public ResponseEntity<RatingItemDTO> createRating(
            @Valid @RequestBody RatingRequest request,
            @RequestHeader("Authorization") String jwt)
            throws UserException, ProductException {

        User user = userService.findUserProfileByJwt(jwt);

        com.zosh.model.Rating rating = ratingService.createRating(request, user);

        RatingItemDTO dto = toDto(rating);
        return ResponseEntity.ok(dto);
    }

    // Get ratings of a product (with user info)
    @GetMapping("/product/{productId}")
    public ResponseEntity<List<RatingItemDTO>> getProductRatings(
            @PathVariable Long productId) {

        List<com.zosh.model.Rating> ratings =
                ratingService.getProductsRating(productId);

        List<RatingItemDTO> dtos = ratings.stream()
                .map(this::toDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }

    // Get rating summary (average + star distribution)
    @GetMapping("/summary/{productId}")
    public ResponseEntity<ProductRatingStatsDTO> getRatingSummary(
            @PathVariable Long productId) {

        ProductRatingStatsDTO stats = ratingService.getRatingStats(productId);
        return ResponseEntity.ok(stats);
    }

    private RatingItemDTO toDto(com.zosh.model.Rating rating) {
        RatingItemDTO dto = new RatingItemDTO();
        dto.setId(rating.getId());
        dto.setRating(rating.getRating());
        dto.setCreatedAt(rating.getCreatedAt());
        if (rating.getUser() != null) {
            dto.setUserId(rating.getUser().getId());
            dto.setUserName(buildUserName(rating.getUser()));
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
