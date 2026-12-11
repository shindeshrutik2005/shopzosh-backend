package com.zosh.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReturnedProductItemRequest {

    @NotNull(message = "Trial item ID is required")
    private Long trialItemId;

    private String returnCondition;
}