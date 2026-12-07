
package com.zosh.request;

import java.util.Set;

import com.zosh.model.Size;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateProductRequest {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    @Min(0)
    private Integer price;

    @NotNull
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

    @NotBlank
    private String topLavelCategory;

    @NotBlank
    private String secondLavelCategory;

    @NotBlank
    private String thirdLavelCategory;
}
