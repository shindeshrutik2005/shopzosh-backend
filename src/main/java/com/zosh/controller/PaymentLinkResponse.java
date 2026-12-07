package com.zosh.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentLinkResponse {

    @JsonProperty("payment_link_url")
    private String paymentLinkUrl;

    @JsonProperty("payment_link_id")
    private String paymentLinkId;
}
