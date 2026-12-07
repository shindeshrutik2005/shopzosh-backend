
package com.zosh.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddItemRequest {

    @NotNull
    private Long productId;

    private String size;

    @Min(1)
    private int quantity = 1;
}
