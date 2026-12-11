package com.zosh.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialPaymentVerificationResponse {

    private Boolean success;
    private String message;
    private Long trialBookingId;
    private String trialId;
    private String paymentStatus;
}