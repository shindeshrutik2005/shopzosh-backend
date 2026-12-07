package com.zosh.response;

import java.util.List;
import lombok.Data;

@Data
public class ProductRatingStatsDTO {

    private Double averageRating;
    private Integer totalRatings;
    private List<StarDistributionDTO> starDistribution;
}
