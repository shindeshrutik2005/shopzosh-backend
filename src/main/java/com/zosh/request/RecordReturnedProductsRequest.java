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
public class RecordReturnedProductsRequest {

    @NotNull(message = "Trial booking ID is required")
    private Long trialBookingId;

    @NotNull(message = "Returned product items are required")
    @Size(min = 1, message = "At least 1 returned product must be provided")
    private List<ReturnedProductItemRequest> returnedItems;
}