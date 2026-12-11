package com.zosh.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.zosh.model.TryBag;

@Repository
public interface TryBagRepository extends JpaRepository<TryBag, Long> {
    TryBag findByUserId(Long userId);
}