package com.zosh.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.exception.UserException;
import com.zosh.model.Order;
import com.zosh.model.User;
import com.zosh.response.CustomerSummaryResponse;
import com.zosh.repository.OrderRepository;
import com.zosh.repository.UserRepository;

@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminCustomerController(UserRepository userRepository,
                                   OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    private boolean isPaid(String status) {
        return "PAID".equalsIgnoreCase(status)
                || "COMPLETED".equalsIgnoreCase(status)
                || "SUCCESS".equalsIgnoreCase(status);
    }

    // Get all registered accounts - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<CustomerSummaryResponse>> getAllCustomers() {

        List<User> allUsers = userRepository.findAll();

        List<CustomerSummaryResponse> customers = allUsers.stream()
                .map(user -> {
                    List<Order> userOrders = orderRepository.findByUserId(user.getId());
                    Integer orderCount = userOrders.size();
                    Double totalSpent = userOrders.stream()
                            .filter(order -> isPaid(order.getPaymentDetails() != null ? order.getPaymentDetails().getStatus() : null))
                            .mapToDouble(order -> order.getTotalDiscountedPrice() != null ? order.getTotalDiscountedPrice() : 0.0)
                            .sum();
                    return new CustomerSummaryResponse(user, orderCount, totalSpent);
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(customers);
    }

    // Get account details by ID - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{customerId}")
    public ResponseEntity<User> getCustomerById(
            @PathVariable Long customerId) throws UserException {

        User user = userRepository.findById(customerId)
                .orElseThrow(() -> new UserException("Account not found with id: " + customerId));

        return ResponseEntity.ok(user);
    }

    // Get account order history - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{customerId}/orders")
    public ResponseEntity<List<Order>> getCustomerOrders(
            @PathVariable Long customerId) throws UserException {

        User user = userRepository.findById(customerId)
                .orElseThrow(() -> new UserException("Account not found with id: " + customerId));

        List<Order> orders = orderRepository.findByUserId(customerId);
        return ResponseEntity.ok(orders);
    }
}
