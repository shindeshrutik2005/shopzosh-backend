package com.zosh.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zosh.model.OrderStatusHistory;

@Repository
public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, Long> {

    @Query("select h from OrderStatusHistory h where h.order.id = :orderId order by h.updatedAt asc")
    List<OrderStatusHistory> findByOrderIdOrderByUpdatedAtAsc(@Param("orderId") Long orderId);
}
