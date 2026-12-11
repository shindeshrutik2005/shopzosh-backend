package com.zosh.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialItemResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String productBrand;
    private String productImageUrl;
    private Integer discountedPrice;
    private String size;
    private String color;
    private Boolean isPurchased;
    private Boolean isReturned;
    private LocalDateTime returnedAt;
    private String returnCondition;
    private Boolean stockReserved;
}