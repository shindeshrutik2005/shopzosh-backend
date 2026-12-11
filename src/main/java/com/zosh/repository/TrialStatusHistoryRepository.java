package com.zosh.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.zosh.model.TrialStatusHistory;

@Repository
public interface TrialStatusHistoryRepository extends JpaRepository<TrialStatusHistory, Long> {
    List<TrialStatusHistory> findByTrialBookingIdOrderByUpdatedAtAsc(Long trialBookingId);
}