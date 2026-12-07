
package com.zosh.controller;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.zosh.exception.OrderException;
import com.zosh.exception.UserException;
import com.zosh.model.Address;
import com.zosh.model.Order;
import com.zosh.model.User;
import com.zosh.repository.AddressRepository;
import com.zosh.service.OrderService;
import com.zosh.service.UserService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;
    private final AddressRepository addressRepository;

    public OrderController(
            OrderService orderService,
            UserService userService,
            AddressRepository addressRepository) {

        this.orderService = orderService;
        this.userService = userService;
        this.addressRepository = addressRepository;
    }

    // Create order
    @PostMapping("/create/{addressId}")
    public ResponseEntity<Order> createOrder(
            @PathVariable Long addressId,
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);

        Address address = addressRepository.findById(addressId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Address not found"));

        if (address.getUser() == null
                || !address.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException(
                    "This address does not belong to the logged-in user");
        }

        Order order = orderService.createOrder(user, address);

        return ResponseEntity.ok(order);
    }

    // Get logged-in user's order history
    @GetMapping("/user")
    public ResponseEntity<List<Order>> getUserOrderHistory(
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);

        List<Order> orders =
                orderService.usersOrderHistory(user.getId());

        return ResponseEntity.ok(orders);
    }

    // Get a particular order
    @GetMapping("/{orderId}")
    public ResponseEntity<Order> findOrderById(
            @PathVariable Long orderId,
            @RequestHeader("Authorization") String jwt)
            throws UserException, OrderException {

        User user = userService.findUserProfileByJwt(jwt);

        Order order = orderService.findOrderById(orderId);

        if (order.getUser() == null
                || !order.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException(
                    "You are not allowed to access this order");
        }

        return ResponseEntity.ok(order);
    }

    // Get all orders - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public ResponseEntity<List<Order>> getAllOrders() {

        return ResponseEntity.ok(orderService.getAllOrders());
    }

    // Get cancelled orders - Admin only (paid orders cancelled by customer)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/cancelled")
    public ResponseEntity<List<Order>> getCancelledOrders() {

        return ResponseEntity.ok(orderService.getCancelledOrders());
    }

    // Update order status - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/placed")
    public ResponseEntity<Order> placedOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(orderService.placedOrder(orderId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/confirmed")
    public ResponseEntity<Order> confirmedOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(orderService.confirmedOrder(orderId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/shipped")
    public ResponseEntity<Order> shippedOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(orderService.shippedOrder(orderId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/out-for-delivery")
    public ResponseEntity<Order> outForDeliveryOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(orderService.outForDeliveryOrder(orderId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/delivered")
    public ResponseEntity<Order> deliveredOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(orderService.deliveredOrder(orderId));
    }

    // Cancel order
    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<Order> cancelOrder(
            @PathVariable Long orderId,
            @RequestHeader("Authorization") String jwt)
            throws UserException, OrderException {

        User user = userService.findUserProfileByJwt(jwt);

        Order order = orderService.findOrderById(orderId);

        if (order.getUser() == null
                || !order.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException(
                    "You are not allowed to cancel this order");
        }

        return ResponseEntity.ok(
                orderService.cancledOrder(orderId));
    }

    // Cancel order - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/{orderId}/cancel")
    public ResponseEntity<Order> adminCancelOrder(
            @PathVariable Long orderId) throws OrderException {

        return ResponseEntity.ok(
                orderService.adminCancelOrder(orderId));
    }

    // Delete order - Admin only
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{orderId}")
    public ResponseEntity<String> deleteOrder(
            @PathVariable Long orderId) throws OrderException {

        orderService.deleteOrder(orderId);

        return ResponseEntity.ok("Order deleted successfully");
    }
}
