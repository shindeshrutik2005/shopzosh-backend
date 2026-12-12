package com.zosh.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.zosh.enums.TrialStatus;
import com.zosh.model.TrialBooking;

@Repository
public interface TrialBookingRepository extends JpaRepository<TrialBooking, Long> {

    List<TrialBooking> findByUserIdOrderByBookingDateDesc(Long userId);

    Optional<TrialBooking> findByTrialId(String trialId);

    List<TrialBooking> findByTrialStatusOrderByBookingDateDesc(TrialStatus status);

    List<TrialBooking> findByTrialStatusInOrderByBookingDateDesc(List<TrialStatus> statuses);

    Page<TrialBooking> findByTrialStatusInOrderByBookingDateDesc(List<TrialStatus> statuses, Pageable pageable);

    List<TrialBooking> findByUserIdAndTrialStatusOrderByBookingDateDesc(Long userId, TrialStatus status);

    Optional<TrialBooking> findFirstByUserIdAndPaymentStatusOrderByBookingDateDesc(Long userId, String paymentStatus);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.trialStatus = ?1")
    long countByTrialStatus(TrialStatus status);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.trialStatus IN (?1)")
    long countByTrialStatusIn(List<TrialStatus> statuses);

    List<TrialBooking> findByPaymentStatusAndTrialStatus(String paymentStatus, TrialStatus status);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.trialStatus = ?1 AND tb.isRead = false")
    long countUnreadByTrialStatus(TrialStatus status);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.trialStatus IN (?1) AND tb.isRead = false")
    long countUnreadByTrialStatusIn(List<TrialStatus> statuses);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.bookingDate BETWEEN ?1 AND ?2")
    long countByBookingDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    @Query("SELECT COUNT(tb) FROM TrialBooking tb WHERE tb.paymentStatus = 'PAID' AND tb.bookingDate BETWEEN ?1 AND ?2")
    long countPaidByBookingDateBetween(LocalDateTime startDate, LocalDateTime endDate);
}