package com.zosh.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.zosh.model.TrialItem;

@Repository
public interface TrialItemRepository extends JpaRepository<TrialItem, Long> {
    List<TrialItem> findByTrialBookingId(Long trialBookingId);
}