
package com.zosh.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zosh.model.Rating;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {

    @Query("SELECT r FROM Rating r LEFT JOIN FETCH r.user WHERE r.product.id = :productId")
    List<Rating> getAllProductsRating(
            @Param("productId") Long productId
    );

    @Query("SELECT r FROM Rating r LEFT JOIN FETCH r.user WHERE r.product.id = :productId AND r.user.id = :userId")
    Rating findByProductIdAndUserId(
            @Param("productId") Long productId,
            @Param("userId") Long userId
    );
}
