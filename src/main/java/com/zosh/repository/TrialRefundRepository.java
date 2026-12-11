package com.zosh.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.zosh.model.TrialRefund;

@Repository
public interface TrialRefundRepository extends JpaRepository<TrialRefund, Long> {
    Optional<TrialRefund> findByTrialBookingId(Long trialBookingId);
    Optional<TrialRefund> findByRazorpayRefundId(String razorpayRefundId);
}