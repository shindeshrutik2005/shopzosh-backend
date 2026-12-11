package com.zosh.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.zosh.model.TrialPayment;

@Repository
public interface TrialPaymentRepository extends JpaRepository<TrialPayment, Long> {
    Optional<TrialPayment> findByTrialBookingId(Long trialBookingId);
    Optional<TrialPayment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<TrialPayment> findByRazorpayPaymentId(String razorpayPaymentId);
}