package com.zosh.service;

import java.util.List;

import com.zosh.exception.OrderException;
import com.zosh.model.Address;
import com.zosh.model.Order;
import com.zosh.model.User;
import com.zosh.response.DashboardStatsResponse;

public interface OrderService {

    public Order createOrder(User user, Address shippingAdress);

    public Order findOrderById(Long orderId) throws OrderException;

    public Order savePaymentLinkDetails(
            Long orderId,
            String paymentLinkId,
            String referenceId,
            String linkStatus) throws OrderException;

    public Order updatePaymentDetails(
            Long orderId,
            String paymentId,
            String paymentLinkId,
            String referenceId,
            String linkStatus,
            String paymentStatus) throws OrderException;

    public List<Order> usersOrderHistory(Long userId);

    public Order placedOrder(Long orderId) throws OrderException;

    public Order confirmedOrder(Long orderId) throws OrderException;

    public Order shippedOrder(Long orderId) throws OrderException;

    public Order outForDeliveryOrder(Long orderId) throws OrderException;

    public Order deliveredOrder(Long orderId) throws OrderException;

    public Order cancledOrder(Long orderId) throws OrderException;

    public Order adminCancelOrder(Long orderId) throws OrderException;

    public List<Order> getAllOrders();

    public List<Order> getCancelledOrders();

    public DashboardStatsResponse getDashboardStats();

    public DashboardStatsResponse getDashboardStatsByPeriod(String period);

    public void deleteOrder(Long orderId) throws OrderException;
}