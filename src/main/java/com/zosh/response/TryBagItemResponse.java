package com.zosh.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TryBagItemResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String productBrand;
    private String productImageUrl;
    private Integer price;
    private Integer discountedPrice;
    private Integer discountPercentage;
    private String size;
    private String color;
    private Integer stockQuantity;
    private LocalDateTime createdAt;
    private Integer groupNumber;
}