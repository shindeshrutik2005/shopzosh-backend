package com.zosh.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zosh.model.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

    @Query("select o from Order o where o.orderDate >= :startDate and o.orderDate <= :endDate order by o.orderDate desc")
    List<Order> findByOrderDateBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("select sum(o.totalDiscountedPrice) from Order o where o.orderDate >= :startDate and o.orderDate <= :endDate and (o.paymentDetails.status = 'PAID' or o.paymentDetails.status = 'COMPLETED' or o.paymentDetails.status = 'SUCCESS' or o.orderStatus in ('PLACED', 'CONFIRMED', 'SHIPPED', 'DELIVERED'))")
    Double getTotalSalesByPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("select count(o) from Order o where o.orderDate >= :startDate and o.orderDate <= :endDate")
    Long getTotalOrdersByPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("select count(o) from Order o where o.orderDate >= :startDate and o.orderDate <= :endDate and o.orderStatus = 'DELIVERED'")
    Long getDeliveredOrdersByPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("select o.orderStatus, count(o) from Order o where o.orderDate >= :startDate and o.orderDate <= :endDate group by o.orderStatus")
    List<Object[]> getOrderStatusCountsByPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}