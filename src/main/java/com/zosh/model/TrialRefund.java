package com.zosh.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "trial_refunds")
public class TrialRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @OneToOne
    @JoinColumn(name = "trial_booking_id", nullable = false, unique = true)
    private TrialBooking trialBooking;

    @Column(name = "razorpay_refund_id")
    private String razorpayRefundId;

    @Column(name = "razorpay_payment_id", nullable = false)
    private String razorpayPaymentId;

    @Column(name = "refund_amount_paise", nullable = false)
    private Long refundAmountPaise;

    @Column(name = "currency", nullable = false)
    private String currency = "INR";

    @Column(name = "refund_status")
    private String refundStatus;

    @Column(name = "refund_reason")
    private String refundReason;

    @Column(name = "initiated_at")
    private LocalDateTime initiatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "retry_count")
    private Integer retryCount = 0;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (initiatedAt == null) {
            initiatedAt = LocalDateTime.now();
        }
    }
}