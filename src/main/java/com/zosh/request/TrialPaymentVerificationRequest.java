package com.zosh.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialPaymentVerificationRequest {

    private String razorpayOrderId;

    @NotBlank(message = "Razorpay payment ID is required")
    private String razorpayPaymentId;

    @NotBlank(message = "Razorpay payment link ID is required")
    private String razorpayPaymentLinkId;

    @NotBlank(message = "Razorpay payment link reference ID is required")
    private String razorpayPaymentLinkReferenceId;

    @NotBlank(message = "Razorpay payment link status is required")
    private String razorpayPaymentLinkStatus;

    @NotBlank(message = "Razorpay signature is required")
    private String razorpaySignature;
}