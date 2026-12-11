package com.zosh.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialCheckoutRequest {

    @NotNull(message = "Product IDs are required")
    @Size(min = 5, max = 5, message = "Exactly 5 products must be selected")
    private List<Long> productIds;

    @NotNull(message = "Sizes are required")
    @Size(min = 5, max = 5, message = "Exactly 5 sizes must be provided")
    private List<String> sizes;

    @NotNull(message = "Delivery address is required")
    private DeliveryAddressRequest deliveryAddress;
}