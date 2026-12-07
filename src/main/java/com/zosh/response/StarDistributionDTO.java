package com.zosh.response;

import lombok.Data;

@Data
public class StarDistributionDTO {

    private Integer stars;
    private Long count;
    private Double percentage;
}
