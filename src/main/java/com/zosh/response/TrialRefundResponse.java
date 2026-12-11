package com.zosh.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialRefundResponse {

    private Long id;
    private String razorpayRefundId;
    private String razorpayPaymentId;
    private Long refundAmountPaise;
    private String currency;
    private String refundStatus;
    private String refundReason;
    private LocalDateTime initiatedAt;
    private LocalDateTime completedAt;
    private Integer retryCount;
}