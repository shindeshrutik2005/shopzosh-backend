package com.zosh.request;

import java.util.Set;

import com.zosh.model.Size;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class UpdateProductRequest {

    private String title;

    private String description;

    @Min(0)
    private Integer price;

    @Min(0)
    private Integer discountedPrice;

    @Min(0)
    private Integer discountPersent;

    @Min(0)
    private Integer quantity;

    private String brand;

    private String color;

    private Set<Size> size;

    private String imageUrl;

    private String topLavelCategory;

    private String secondLavelCategory;

    private String thirdLavelCategory;
}
