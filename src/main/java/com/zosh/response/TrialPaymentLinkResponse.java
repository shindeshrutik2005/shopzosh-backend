package com.zosh.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialPaymentLinkResponse {

    private String paymentLinkUrl;
    private String paymentLinkId;
}