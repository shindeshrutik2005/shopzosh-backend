package com.zosh.response;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.zosh.enums.TrialStatus;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrialBookingResponse {

    private Long id;
    private String trialId;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerMobile;
    private List<TrialItemResponse> items;
    private TrialAddressSnapshotResponse deliveryAddress;
    private Integer trialFee;
    private TrialStatus trialStatus;
    private String paymentStatus;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String razorpayPaymentLinkId;
    private String razorpayPaymentLinkReferenceId;
    private String razorpayPaymentLinkStatus;
    private LocalDateTime bookingDate;
    private LocalDateTime dispatchedAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;
    private Boolean isRead;
    private List<TrialStatusHistoryResponse> statusHistory;
    private TrialRefundResponse refund;
}