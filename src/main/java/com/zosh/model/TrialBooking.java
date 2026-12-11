package com.zosh.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.zosh.enums.TrialStatus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "trial_bookings")
public class TrialBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @Column(name = "trial_id", unique = true, nullable = false)
    private String trialId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToMany(mappedBy = "trialBooking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TrialItem> items = new ArrayList<>();

    @Embedded
    private TrialAddressSnapshot deliveryAddress = new TrialAddressSnapshot();

    @Column(name = "trial_fee", nullable = false)
    private Integer trialFee = 50;

    @Enumerated(EnumType.STRING)
    @Column(name = "trial_status", nullable = false)
    private TrialStatus trialStatus = TrialStatus.BOOKED;

    @Column(name = "payment_status")
    private String paymentStatus;

    @Column(name = "razorpay_order_id")
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id")
    private String razorpayPaymentId;

    @Column(name = "razorpay_payment_link_id")
    private String razorpayPaymentLinkId;

    @Column(name = "razorpay_payment_link_reference_id")
    private String razorpayPaymentLinkReferenceId;

    @Column(name = "razorpay_payment_link_status")
    private String razorpayPaymentLinkStatus;

    @JsonIgnore
    @OneToMany(mappedBy = "trialBooking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TrialStatusHistory> statusHistory = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "trialBooking", cascade = CascadeType.ALL, orphanRemoval = true)
    private TrialPayment payment;

    @JsonIgnore
    @OneToOne(mappedBy = "trialBooking", cascade = CascadeType.ALL, orphanRemoval = true)
    private TrialRefund refund;

    private LocalDateTime bookingDate;

    private LocalDateTime dispatchedAt;

    private LocalDateTime completedAt;

    private LocalDateTime cancelledAt;

    @Column(name = "is_read", nullable = false)
    private Boolean isRead = false;

    @PrePersist
    protected void onCreate() {
        if (bookingDate == null) {
            bookingDate = LocalDateTime.now();
        }
        if (trialId == null || trialId.isBlank()) {
            trialId = "TB" + System.currentTimeMillis();
        }
    }
}