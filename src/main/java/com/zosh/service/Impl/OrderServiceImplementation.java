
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
import com.zosh.enums.TrialStatus;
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
import com.zosh.repository.TrialBookingRepository;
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
    private final TrialBookingRepository trialBookingRepository;

    public OrderServiceImplementation(
            CartRepository cartRepository,
            OrderRepository orderRepository,
            UserRepository userRepository,
            ProductsRepository productsRepository,
            OrderStatusHistoryRepository statusHistoryRepository,
            TrialBookingRepository trialBookingRepository) {

        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.productsRepository = productsRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.trialBookingRepository = trialBookingRepository;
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

        Long trialCount = trialBookingRepository.countByTrialStatusIn(
                List.of(TrialStatus.BOOKED, TrialStatus.OUT_FOR_TRIAL, TrialStatus.COMPLETED)
        );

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
                    .filter(order -> isPaid(paymentDetails(order).getStatus())
                            || "PLACED".equalsIgnoreCase(order.getOrderStatus())
                            || "CONFIRMED".equalsIgnoreCase(order.getOrderStatus())
                            || "SHIPPED".equalsIgnoreCase(order.getOrderStatus())
                            || "DELIVERED".equalsIgnoreCase(order.getOrderStatus()))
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
                trialCount,
                monthlySales,
                recentOrders,
                recentProducts,
                lowStockProducts,
                (String) null, (Double) null, (Long) null, (Long) null,
                (List<DashboardStatsResponse.ChartDataPoint>) null,
                (List<DashboardStatsResponse.ChartDataPoint>) null,
                (List<DashboardStatsResponse.OrderStatusCount>) null,
                (List<DashboardStatsResponse.RecentOrderResponse>) null
        );
    }

    @Override
    public DashboardStatsResponse getDashboardStatsByPeriod(String period) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate;
        LocalDateTime endDate = now;

        switch (period.toLowerCase()) {
            case "today":
                startDate = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
                break;
            case "weekly":
                startDate = now.minusDays(6).withHour(0).withMinute(0).withSecond(0).withNano(0);
                break;
            case "monthly":
                startDate = now.withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
                break;
            default:
                startDate = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        }

        List<User> allUsers = userRepository.findAll();
        List<Product> allProducts = productsRepository.findAll();

        Long totalCustomers = allUsers.stream()
                .filter(user -> Role.ROLE_USER.equals(user.getRole()))
                .count();

        Long totalProducts = (long) allProducts.size();

        Double periodTotalSales = orderRepository.getTotalSalesByPeriod(startDate, endDate);
        if (periodTotalSales == null) periodTotalSales = 0.0;

        Long periodTotalOrders = orderRepository.getTotalOrdersByPeriod(startDate, endDate);
        if (periodTotalOrders == null) periodTotalOrders = 0L;

        Long periodDeliveredOrders = orderRepository.getDeliveredOrdersByPeriod(startDate, endDate);
        if (periodDeliveredOrders == null) periodDeliveredOrders = 0L;

        Long trialCount = trialBookingRepository.countPaidByBookingDateBetween(startDate, endDate);

        List<Order> periodOrders = orderRepository.findByOrderDateBetween(startDate, endDate);

        List<DashboardStatsResponse.ChartDataPoint> salesChartData = buildSalesChartData(periodOrders, period, startDate, endDate);
        List<DashboardStatsResponse.ChartDataPoint> orderHistoryChartData = buildOrderHistoryChartData(periodOrders, period, startDate, endDate);
        List<DashboardStatsResponse.OrderStatusCount> orderStatusChartData = buildOrderStatusChartData(startDate, endDate);
        List<DashboardStatsResponse.RecentOrderResponse> recentOrdersDetailed = buildRecentOrdersDetailed(periodOrders);

        return new DashboardStatsResponse(
                periodTotalOrders,
                periodTotalSales,
                totalCustomers,
                totalProducts,
                trialCount,
                null,
                null,
                null,
                null,
                period.toLowerCase(),
                periodTotalSales,
                periodTotalOrders,
                periodDeliveredOrders,
                salesChartData,
                orderHistoryChartData,
                orderStatusChartData,
                recentOrdersDetailed
        );
    }

    private List<DashboardStatsResponse.ChartDataPoint> buildSalesChartData(List<Order> orders, String period, LocalDateTime startDate, LocalDateTime endDate) {
        List<DashboardStatsResponse.ChartDataPoint> chartData = new ArrayList<>();

        if ("today".equalsIgnoreCase(period)) {
            for (int hour = 0; hour < 24; hour++) {
                LocalDateTime hourStart = startDate.withHour(hour);
                LocalDateTime hourEnd = hourStart.plusHours(1).minusSeconds(1);
                Double hourSales = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(hourStart)
                                && !o.getOrderDate().isAfter(hourEnd))
                        .filter(o -> isPaid(paymentDetails(o).getStatus())
                                || "PLACED".equalsIgnoreCase(o.getOrderStatus())
                                || "CONFIRMED".equalsIgnoreCase(o.getOrderStatus())
                                || "SHIPPED".equalsIgnoreCase(o.getOrderStatus())
                                || "DELIVERED".equalsIgnoreCase(o.getOrderStatus()))
                        .mapToDouble(o -> o.getTotalDiscountedPrice() != null ? o.getTotalDiscountedPrice() : 0.0)
                        .sum();
                String label = String.format("%02d:00", hour);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, hourSales, hourStart.toLocalDate().toString()));
            }
        } else if ("weekly".equalsIgnoreCase(period)) {
            for (int i = 0; i < 7; i++) {
                LocalDateTime dayStart = startDate.plusDays(i).withHour(0).withMinute(0).withSecond(0).withNano(0);
                LocalDateTime dayEnd = dayStart.plusDays(1).minusSeconds(1);
                Double daySales = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(dayStart)
                                && !o.getOrderDate().isAfter(dayEnd))
                        .filter(o -> isPaid(paymentDetails(o).getStatus())
                                || "PLACED".equalsIgnoreCase(o.getOrderStatus())
                                || "CONFIRMED".equalsIgnoreCase(o.getOrderStatus())
                                || "SHIPPED".equalsIgnoreCase(o.getOrderStatus())
                                || "DELIVERED".equalsIgnoreCase(o.getOrderStatus()))
                        .mapToDouble(o -> o.getTotalDiscountedPrice() != null ? o.getTotalDiscountedPrice() : 0.0)
                        .sum();
                String label = dayStart.getDayOfWeek().toString().substring(0, 3);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, daySales, dayStart.toLocalDate().toString()));
            }
        } else if ("monthly".equalsIgnoreCase(period)) {
            int weeksInMonth = (int) java.time.temporal.ChronoUnit.WEEKS.between(startDate.toLocalDate(), endDate.toLocalDate()) + 1;
            for (int week = 0; week < weeksInMonth; week++) {
                LocalDateTime weekStart = startDate.plusWeeks(week);
                LocalDateTime weekEnd = weekStart.plusWeeks(1).minusSeconds(1);
                LocalDateTime adjustedWeekEnd = weekEnd.isAfter(endDate) ? endDate : weekEnd;
                Double weekSales = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(weekStart)
                                && !o.getOrderDate().isAfter(adjustedWeekEnd))
                        .filter(o -> isPaid(paymentDetails(o).getStatus())
                                || "PLACED".equalsIgnoreCase(o.getOrderStatus())
                                || "CONFIRMED".equalsIgnoreCase(o.getOrderStatus())
                                || "SHIPPED".equalsIgnoreCase(o.getOrderStatus())
                                || "DELIVERED".equalsIgnoreCase(o.getOrderStatus()))
                        .mapToDouble(o -> o.getTotalDiscountedPrice() != null ? o.getTotalDiscountedPrice() : 0.0)
                        .sum();
                String label = "Week " + (week + 1);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, weekSales, weekStart.toLocalDate().toString()));
            }
        }

        return chartData;
    }

    private List<DashboardStatsResponse.ChartDataPoint> buildOrderHistoryChartData(List<Order> orders, String period, LocalDateTime startDate, LocalDateTime endDate) {
        List<DashboardStatsResponse.ChartDataPoint> chartData = new ArrayList<>();

        if ("today".equalsIgnoreCase(period)) {
            for (int hour = 0; hour < 24; hour++) {
                LocalDateTime hourStart = startDate.withHour(hour);
                LocalDateTime hourEnd = hourStart.plusHours(1).minusSeconds(1);
                Long hourCount = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(hourStart)
                                && !o.getOrderDate().isAfter(hourEnd))
                        .count();
                String label = String.format("%02d:00", hour);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, hourCount.doubleValue(), hourStart.toLocalDate().toString()));
            }
        } else if ("weekly".equalsIgnoreCase(period)) {
            for (int i = 0; i < 7; i++) {
                LocalDateTime dayStart = startDate.plusDays(i).withHour(0).withMinute(0).withSecond(0).withNano(0);
                LocalDateTime dayEnd = dayStart.plusDays(1).minusSeconds(1);
                Long dayCount = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(dayStart)
                                && !o.getOrderDate().isAfter(dayEnd))
                        .count();
                String label = dayStart.getDayOfWeek().toString().substring(0, 3);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, dayCount.doubleValue(), dayStart.toLocalDate().toString()));
            }
        } else if ("monthly".equalsIgnoreCase(period)) {
            int weeksInMonth = (int) java.time.temporal.ChronoUnit.WEEKS.between(startDate.toLocalDate(), endDate.toLocalDate()) + 1;
            for (int week = 0; week < weeksInMonth; week++) {
                LocalDateTime weekStart = startDate.plusWeeks(week);
                LocalDateTime weekEnd = weekStart.plusWeeks(1).minusSeconds(1);
                LocalDateTime adjustedWeekEnd = weekEnd.isAfter(endDate) ? endDate : weekEnd;
                Long weekCount = orders.stream()
                        .filter(o -> o.getOrderDate() != null
                                && !o.getOrderDate().isBefore(weekStart)
                                && !o.getOrderDate().isAfter(adjustedWeekEnd))
                        .count();
                String label = "Week " + (week + 1);
                chartData.add(new DashboardStatsResponse.ChartDataPoint(label, weekCount.doubleValue(), weekStart.toLocalDate().toString()));
            }
        }

        return chartData;
    }

    private List<DashboardStatsResponse.OrderStatusCount> buildOrderStatusChartData(LocalDateTime startDate, LocalDateTime endDate) {
        List<Object[]> statusCounts = orderRepository.getOrderStatusCountsByPeriod(startDate, endDate);

        java.util.Map<String, String> statusColors = new java.util.HashMap<>();
        statusColors.put("PENDING", "#f97316");
        statusColors.put("PLACED", "#3b82f6");
        statusColors.put("CONFIRMED", "#a855f7");
        statusColors.put("SHIPPED", "#06b6d4");
        statusColors.put("OUT_FOR_DELIVERY", "#14b8a6");
        statusColors.put("DELIVERED", "#22c55e");
        statusColors.put("CANCELLED", "#ef4444");

        List<DashboardStatsResponse.OrderStatusCount> chartData = new ArrayList<>();
        for (Object[] row : statusCounts) {
            String status = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            String color = statusColors.getOrDefault(status.toUpperCase(), "#6b7280");
            chartData.add(new DashboardStatsResponse.OrderStatusCount(status, count, color));
        }

        return chartData;
    }

    private List<DashboardStatsResponse.RecentOrderResponse> buildRecentOrdersDetailed(List<Order> orders) {
        List<DashboardStatsResponse.RecentOrderResponse> recentOrders = new ArrayList<>();

        List<Order> sortedOrders = orders.stream()
                .sorted((o1, o2) -> {
                    LocalDateTime d1 = o1.getCreateAt() != null ? o1.getCreateAt() : LocalDateTime.MIN;
                    LocalDateTime d2 = o2.getCreateAt() != null ? o2.getCreateAt() : LocalDateTime.MIN;
                    return d2.compareTo(d1);
                })
                .limit(10)
                .collect(Collectors.toList());

        for (Order order : sortedOrders) {
            if (order.getOrderItems() != null && !order.getOrderItems().isEmpty()) {
                for (com.zosh.model.OrderItem item : order.getOrderItems()) {
                    String productName = item.getProduct() != null ? item.getProduct().getTitle() : "Unknown Product";
                    String customerName = order.getUser() != null
                            ? (order.getUser().getFirstName() + " " + order.getUser().getLastName()).trim()
                            : "Unknown Customer";

                    recentOrders.add(new DashboardStatsResponse.RecentOrderResponse(
                            order.getId(),
                            order.getOrderId(),
                            productName,
                            customerName,
                            order.getOrderDate(),
                            order.getOrderStatus(),
                            order.getTotalDiscountedPrice()
                    ));
                }
            } else {
                String customerName = order.getUser() != null
                        ? (order.getUser().getFirstName() + " " + order.getUser().getLastName()).trim()
                        : "Unknown Customer";

                recentOrders.add(new DashboardStatsResponse.RecentOrderResponse(
                        order.getId(),
                        order.getOrderId(),
                        "No items",
                        customerName,
                        order.getOrderDate(),
                        order.getOrderStatus(),
                        order.getTotalDiscountedPrice()
                ));
            }
        }

        return recentOrders;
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
