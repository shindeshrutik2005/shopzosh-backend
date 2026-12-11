package com.zosh.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.zosh.model.TryBagItem;

@Repository
public interface TryBagItemRepository extends JpaRepository<TryBagItem, Long> {
    List<TryBagItem> findByTryBagId(Long tryBagId);
    
    @Query("SELECT i FROM TryBagItem i WHERE i.tryBag.id = :tryBagId AND i.groupNumber = :groupNumber ORDER BY i.createdAt")
    List<TryBagItem> findByTryBagIdAndGroupNumber(Long tryBagId, Integer groupNumber);
    
    @Query("SELECT MAX(i.groupNumber) FROM TryBagItem i WHERE i.tryBag.id = :tryBagId")
    Integer findMaxGroupNumberByTryBagId(Long tryBagId);
    
    Optional<TryBagItem> findByTryBagIdAndProductIdAndSize(Long tryBagId, Long productId, String size);
    void deleteByTryBagIdAndProductIdAndSize(Long tryBagId, Long productId, String size);
    void deleteByTryBagId(Long tryBagId);
}