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
@Table(name = "trial_payments")
public class TrialPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @OneToOne
    @JoinColumn(name = "trial_booking_id", nullable = false, unique = true)
    private TrialBooking trialBooking;

    @Column(name = "razorpay_order_id", nullable = false)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id")
    private String razorpayPaymentId;

    @Column(name = "razorpay_payment_link_id")
    private String razorpayPaymentLinkId;

    @Column(name = "razorpay_payment_link_reference_id")
    private String razorpayPaymentLinkReferenceId;

    @Column(name = "razorpay_payment_link_status")
    private String razorpayPaymentLinkStatus;

    @Column(name = "razorpay_payment_link_url")
    private String razorpayPaymentLinkUrl;

    @Column(name = "amount_paise", nullable = false)
    private Long amountPaise;

    @Column(name = "currency", nullable = false)
    private String currency = "INR";

    @Column(name = "payment_status")
    private String paymentStatus;

    @Column(name = "verified")
    private Boolean verified = false;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}