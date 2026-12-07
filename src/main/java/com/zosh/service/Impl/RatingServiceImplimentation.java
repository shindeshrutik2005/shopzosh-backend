
package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.zosh.exception.ProductException;
import com.zosh.model.Product;
import com.zosh.model.Rating;
import com.zosh.model.User;
import com.zosh.repository.ProductsRepository;
import com.zosh.repository.RatingRepository;
import com.zosh.repository.UserRepository;
import com.zosh.response.ProductRatingStatsDTO;
import com.zosh.response.StarDistributionDTO;
import com.zosh.service.ProductService;
import com.zosh.service.RatingService;
import com.zosh.service.UserService;

@Service
public class RatingServiceImplimentation implements RatingService {

	@Autowired
    private  RatingRepository ratingRepository;
	
	@Autowired
    private  ProductService productService;

	@Autowired
    private  ProductsRepository productsRepository;

	@Autowired
    private  UserRepository userRepository;

	@Autowired
    private  UserService userService;


    @Override
    public Rating createRating(
            com.zosh.request.RatingRequest req,
            User user) throws ProductException {

        Product product = productService.findProductById(req.getProductId());

        Rating existingRating = ratingRepository.findByProductIdAndUserId(product.getId(), user.getId());

        Rating rating;
        if (existingRating != null) {
            rating = existingRating;
            rating.setRating(req.getRating());
            rating.setCreatedAt(LocalDateTime.now());
        } else {
            rating = new Rating();
            rating.setProduct(product);
            rating.setUser(user);
            rating.setRating(req.getRating());
            rating.setCreatedAt(LocalDateTime.now());
        }

        Rating savedRating = ratingRepository.save(rating);
        List<Rating> allRatings = ratingRepository.getAllProductsRating(product.getId());
        product.setNumRatings(allRatings.size());
        productsRepository.save(product);

        return savedRating;
    }

    @Override
    public List<Rating> getProductsRating(Long productId) {

        return ratingRepository.getAllProductsRating(productId);
    }

    @Override
    public ProductRatingStatsDTO getRatingStats(Long productId) {

        List<Rating> ratings = ratingRepository.getAllProductsRating(productId);
        Integer totalRatings = ratings.size();

        ProductRatingStatsDTO stats = new ProductRatingStatsDTO();
        stats.setTotalRatings(totalRatings);

        if (totalRatings == 0 || totalRatings == null) {
            stats.setAverageRating(0.0);
            stats.setStarDistribution(List.of());
            return stats;
        }

        double sum = ratings.stream()
                .mapToDouble(Rating::getRating)
                .sum();
        double average = sum / totalRatings;
        stats.setAverageRating(Math.round(average * 10.0) / 10.0);

        Map<Integer, Long> distribution = ratings.stream()
                .collect(Collectors.groupingBy(
                        r -> (int) Math.round(r.getRating()),
                        Collectors.counting()
                ));

        List<StarDistributionDTO> starDistribution = java.util.stream.IntStream.rangeClosed(1, 5)
                .mapToObj(stars -> {
                    Long count = distribution.getOrDefault(stars, 0L);
                    double percentage = totalRatings > 0 ? (count.doubleValue() / totalRatings) * 100.0 : 0.0;
                    StarDistributionDTO dto = new StarDistributionDTO();
                    dto.setStars(stars);
                    dto.setCount(count);
                    dto.setPercentage(Math.round(percentage * 10.0) / 10.0);
                    return dto;
                })
                .collect(Collectors.toList());

        stats.setStarDistribution(starDistribution);
        return stats;
    }
}
