package com.zosh.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialProductPurchaseRequest {

    @NotNull(message = "Trial booking ID is required")
    private Long trialBookingId;

    @NotNull(message = "Product IDs to purchase are required")
    @Size(min = 1, max = 5, message = "At least 1 and at most 5 products must be selected")
    private List<Long> trialItemIds;
}