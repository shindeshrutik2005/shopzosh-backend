
package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zosh.enums.Role;
import com.zosh.exception.OrderException;
import com.zosh.model.Address;
import com.zosh.model.Cart;
import com.zosh.model.CartItem;
import com.zosh.model.Order;
import com.zosh.model.OrderItem;
import com.zosh.model.OrderStatusHistory;
import com.zosh.model.PaymentDetails;
import com.zosh.model.Product;
import com.zosh.model.User;
import com.zosh.repository.CartRepository;
import com.zosh.repository.OrderRepository;
import com.zosh.repository.OrderStatusHistoryRepository;
import com.zosh.repository.ProductsRepository;
import com.zosh.repository.UserRepository;
import com.zosh.response.DashboardStatsResponse;
import com.zosh.response.DashboardStatsResponse.MonthlySale;
import com.zosh.service.OrderService;

@Service
public class OrderServiceImplementation implements OrderService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductsRepository productsRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;

    public OrderServiceImplementation(
            CartRepository cartRepository,
            OrderRepository orderRepository,
            UserRepository userRepository,
            ProductsRepository productsRepository,
            OrderStatusHistoryRepository statusHistoryRepository) {

        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productsRepository = productsRepository;
        this.statusHistoryRepository = statusHistoryRepository;
    }

    @Override
    @Transactional
    public Order createOrder(User user, Address shippingAdress) {

        Cart cart = cartRepository.findByUserId(user.getId());

        if (cart == null || cart.getCartItems() == null
                || cart.getCartItems().isEmpty()) {
            throw new IllegalStateException("Cart is empty");
        }

        Order order = new Order();

        order.setUser(user);
        order.setOrderId(UUID.randomUUID().toString());
        order.setShippingAddress(shippingAdress);
        order.setOrderDate(LocalDateTime.now());
        order.setCreateAt(LocalDateTime.now());
        order.setOrderStatus("PENDING");

        order.setTotalPrice(cart.getTotalPrice());
        order.setTotalDiscountedPrice(cart.getTotalDiscountedPrice());
        order.setDiscounte(cart.getDiscounte());
        order.setTotalItem(cart.getTotalItem());

        if (order.getPaymentDetails() == null) {
            order.setPaymentDetails(new PaymentDetails());
        }

        order.getPaymentDetails().setStatus("PENDING");

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cart.getCartItems()) {

            OrderItem orderItem = new OrderItem();

            orderItem.setOrder(order);
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setSize(cartItem.getSize());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(cartItem.getPrice());
            orderItem.setDiscountedPrice(cartItem.getDiscountedPrice());
            orderItem.setUserId(user.getId());

            orderItems.add(orderItem);
        }

        order.setOrderItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        cart.getCartItems().clear();
        cart.setTotalPrice(0);
        cart.setTotalDiscountedPrice(0);
        cart.setDiscounte(0);
        cart.setTotalItem(0);

        cartRepository.save(cart);

        return savedOrder;
    }

    @Override
    public Order findOrderById(Long orderId) throws OrderException {

        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderException(
                        "Order not found with id: " + orderId));
    }

    @Override
    @Transactional
    public Order savePaymentLinkDetails(
            Long orderId,
            String paymentLinkId,
            String referenceId,
            String linkStatus) throws OrderException {

        Order order = findOrderForUpdate(orderId);
        ensureOrderCanBePaid(order);

        PaymentDetails details = paymentDetails(order);
        details.setRazorpayPaymentLinkId(paymentLinkId);
        details.setRazorpayPaymentLinkReferenceId(referenceId);
        details.setRazorpayPaymentLinkStatus(linkStatus);
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public Order updatePaymentDetails(
            Long orderId,
            String paymentId,
            String paymentLinkId,
            String referenceId,
            String linkStatus,
            String paymentStatus) throws OrderException {

        Order order = findOrderForUpdate(orderId);
        PaymentDetails details = paymentDetails(order);

        if (isPaid(details.getStatus())) {
            if (Objects.equals(details.getRazorpayPaymentId(), paymentId)
                    && Objects.equals(details.getRazorpayPaymentLinkId(), paymentLinkId)) {
                return order;
            }
            throw new IllegalStateException(
                    "This order has already been paid using a different payment.");
        }
        ensureOrderCanBePaid(order);

        if (!Objects.equals(details.getRazorpayPaymentLinkId(), paymentLinkId)
                || !Objects.equals(
                        details.getRazorpayPaymentLinkReferenceId(), referenceId)) {
            throw new IllegalStateException(
                    "The payment link does not belong to this order.");
        }

        details.setPaymentId(paymentId);
        details.setPaymentMethod("RAZORPAY");
        details.setStatus(paymentStatus);
        details.setRazorpayPaymentLinkId(paymentLinkId);
        details.setRazorpayPaymentLinkReferenceId(referenceId);
        details.setRazorpayPaymentId(paymentId);
        details.setRazorpayPaymentLinkStatus(linkStatus);

        if (isPaid(paymentStatus)) {
            order.setOrderStatus("PLACED");
        }

        return orderRepository.save(order);
    }

    @Override
    public List<Order> usersOrderHistory(Long userId) {

        return orderRepository.findByUserId(userId);
    }

    @Override
    public Order placedOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        ensureCurrentStatus(order, "PENDING");
        return updateOrderStatus(orderId, "PLACED", "ADMIN");
    }

    @Override
    public Order confirmedOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        ensureCurrentStatus(order, "PLACED");
        return updateOrderStatus(orderId, "CONFIRMED", "ADMIN");
    }

    @Override
    public Order shippedOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        ensureCurrentStatus(order, "CONFIRMED");
        return updateOrderStatus(orderId, "SHIPPED", "ADMIN");
    }

    @Override
    public Order outForDeliveryOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        ensureCurrentStatus(order, "SHIPPED");
        return updateOrderStatus(orderId, "OUT_FOR_DELIVERY", "ADMIN");
    }

    @Override
    public Order deliveredOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        ensureCurrentStatus(order, "OUT_FOR_DELIVERY");

        Order updated = updateOrderStatus(orderId, "DELIVERED", "ADMIN");
        updated.setDeliveryDate(LocalDateTime.now());

        return orderRepository.save(updated);
    }

    @Override
    public Order cancledOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        String status = order.getOrderStatus();

        if ("CANCELLED".equalsIgnoreCase(status)) {
            throw new OrderException("Order is already cancelled.");
        }
        if ("DELIVERED".equalsIgnoreCase(status)) {
            throw new OrderException("A delivered order cannot be cancelled.");
        }
        if ("SHIPPED".equalsIgnoreCase(status) || "OUT_FOR_DELIVERY".equalsIgnoreCase(status)) {
            throw new OrderException("Cannot cancel order after it has been shipped.");
        }

        Order updated = updateOrderStatus(orderId, "CANCELLED", "CUSTOMER");
        updated.setCancelledAt(LocalDateTime.now());
        updated.setCancelledBy("CUSTOMER");
        return orderRepository.save(updated);
    }

    private void ensureCurrentStatus(Order order, String expected) throws OrderException {

        String current = order.getOrderStatus();
        if (current == null || current.isBlank()) {
            current = "PENDING";
        }
        if (!expected.equalsIgnoreCase(current)) {
            throw new OrderException(
                    "Invalid status transition: expected " + expected
                            + " but current status is " + current);
        }
    }

    @Override
    public Order adminCancelOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);
        String status = order.getOrderStatus();

        if ("CANCELLED".equalsIgnoreCase(status)) {
            throw new OrderException("Order is already cancelled.");
        }
        if ("DELIVERED".equalsIgnoreCase(status)) {
            throw new OrderException("A delivered order cannot be cancelled.");
        }

        Order updated = updateOrderStatus(orderId, "CANCELLED", "ADMIN");
        updated.setCancelledAt(LocalDateTime.now());
        updated.setCancelledBy("ADMIN");
        return orderRepository.save(updated);
    }

    @Override
    public List<Order> getAllOrders() {

        return orderRepository.findAll();
    }

    @Override
    public List<Order> getCancelledOrders() {

        List<Order> allOrders = orderRepository.findAll();
        return allOrders.stream()
                .filter(order -> "CANCELLED".equalsIgnoreCase(order.getOrderStatus()))
                .filter(order -> isPaid(paymentDetails(order).getStatus()))
                .filter(order -> "CUSTOMER".equalsIgnoreCase(order.getCancelledBy()))
                .collect(Collectors.toList());
    }

    @Override
    public void deleteOrder(Long orderId) throws OrderException {

        Order order = findOrderById(orderId);

        orderRepository.delete(order);
    }

    @Override
    public DashboardStatsResponse getDashboardStats() {

        List<Order> allOrders = orderRepository.findAll();
        List<User> allUsers = userRepository.findAll();
        List<Product> allProducts = productsRepository.findAll();

        Long totalOrders = (long) allOrders.size();

        Double totalSales = allOrders.stream()
                .filter(order -> isPaid(paymentDetails(order).getStatus())
                        || "PLACED".equalsIgnoreCase(order.getOrderStatus())
                        || "CONFIRMED".equalsIgnoreCase(order.getOrderStatus())
                        || "SHIPPED".equalsIgnoreCase(order.getOrderStatus())
                        || "DELIVERED".equalsIgnoreCase(order.getOrderStatus()))
                .mapToDouble(order -> order.getTotalDiscountedPrice() != null ? order.getTotalDiscountedPrice() : 0.0)
                .sum();

        Long totalCustomers = allUsers.stream()
                .filter(user -> Role.ROLE_USER.equals(user.getRole()))
                .count();

        Long totalProducts = (long) allProducts.size();

        // Monthly sales - last 6 months
        LocalDateTime now = LocalDateTime.now();
        List<MonthlySale> monthlySales = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            LocalDateTime monthStart = now.minusMonths(i).withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
            LocalDateTime monthEnd = monthStart.plusMonths(1).minusSeconds(1);
            String monthName = monthStart.getMonth().toString() + " " + monthStart.getYear();

            Double monthSales = allOrders.stream()
                    .filter(order -> order.getOrderDate() != null
                            && !order.getOrderDate().isBefore(monthStart)
                            && !order.getOrderDate().isAfter(monthEnd))
                    .mapToDouble(order -> order.getTotalDiscountedPrice() != null ? order.getTotalDiscountedPrice() : 0.0)
                    .sum();

            monthlySales.add(new MonthlySale(monthName, monthSales));
        }

        // Recent orders - last 5
        List<Order> recentOrders = allOrders.stream()
                .sorted((o1, o2) -> {
                    LocalDateTime d1 = o1.getCreateAt() != null ? o1.getCreateAt() : LocalDateTime.MIN;
                    LocalDateTime d2 = o2.getCreateAt() != null ? o2.getCreateAt() : LocalDateTime.MIN;
                    return d2.compareTo(d1);
                })
                .limit(5)
                .collect(Collectors.toList());

        // Recent products - last 5
        List<Product> recentProducts = allProducts.stream()
                .sorted((p1, p2) -> {
                    LocalDateTime d1 = p1.getCreatedAt() != null ? p1.getCreatedAt() : LocalDateTime.MIN;
                    LocalDateTime d2 = p2.getCreatedAt() != null ? p2.getCreatedAt() : LocalDateTime.MIN;
                    return d2.compareTo(d1);
                })
                .limit(5)
                .collect(Collectors.toList());

        // Low stock products - quantity 0 or all sizes quantity 0
        List<Product> lowStockProducts = allProducts.stream()
                .filter(product -> {
                    if (product.getQuantity() != null && product.getQuantity() <= 0) {
                        return true;
                    }
                    if (product.getSize() != null && !product.getSize().isEmpty()) {
                        return product.getSize().stream().allMatch(s -> s.getQuantity() <= 0);
                    }
                    return false;
                })
                .collect(Collectors.toList());

        return new DashboardStatsResponse(
                totalOrders,
                totalSales,
                totalCustomers,
                totalProducts,
                monthlySales,
                recentOrders,
                recentProducts,
                lowStockProducts
        );
    }

    private Order updateOrderStatus(Long orderId, String status, String updatedBy)
            throws OrderException {

        Order order = findOrderById(orderId);

        order.setOrderStatus(status);

        // Record status history
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setStatus(status);
        history.setUpdatedBy(updatedBy);
        history.setUpdatedAt(LocalDateTime.now());
        order.getStatusHistory().add(history);

        return orderRepository.save(order);
    }

    private Order findOrderForUpdate(Long orderId) throws OrderException {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderException(
                        "Order not found with id: " + orderId));
    }

    private PaymentDetails paymentDetails(Order order) {
        if (order.getPaymentDetails() == null) {
            order.setPaymentDetails(new PaymentDetails());
        }
        return order.getPaymentDetails();
    }

    private void ensureOrderCanBePaid(Order order) {
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw new IllegalStateException("A cancelled order cannot be paid.");
        }
        if (!"PENDING".equalsIgnoreCase(order.getOrderStatus())) {
            throw new IllegalStateException("Only pending orders can be paid.");
        }
        if (isPaid(paymentDetails(order).getStatus())) {
            throw new IllegalStateException("This order has already been paid.");
        }
    }

    private boolean isPaid(String status) {
        return "PAID".equalsIgnoreCase(status)
                || "COMPLETED".equalsIgnoreCase(status)
                || "SUCCESS".equalsIgnoreCase(status);
    }
}
