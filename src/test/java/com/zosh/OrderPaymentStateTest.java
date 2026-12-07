package com.zosh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.zosh.model.Order;
import com.zosh.model.PaymentDetails;
import com.zosh.repository.CartRepository;
import com.zosh.repository.OrderRepository;
import com.zosh.repository.OrderStatusHistoryRepository;
import com.zosh.repository.ProductsRepository;
import com.zosh.repository.UserRepository;
import com.zosh.service.Impl.OrderServiceImplementation;

class OrderPaymentStateTest {

    private final CartRepository cartRepository = mock(CartRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ProductsRepository productsRepository = mock(ProductsRepository.class);
    private final OrderStatusHistoryRepository statusHistoryRepository = mock(OrderStatusHistoryRepository.class);
    private final OrderServiceImplementation orderService =
            new OrderServiceImplementation(cartRepository, orderRepository, userRepository, productsRepository, statusHistoryRepository);

    @Test
    void onlyVerifiedPaidStatusMovesOrderToPlaced() throws Exception {
        Order failedOrder = pendingOrder();
        Order paidOrder = pendingOrder();
        when(orderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(failedOrder), Optional.of(paidOrder));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        orderService.updatePaymentDetails(
                1L, "pay_failed", "plink_1", "1", "created", "FAILED");
        Order result = orderService.updatePaymentDetails(
                1L, "pay_paid", "plink_1", "1", "paid", "PAID");

        assertEquals("PENDING", failedOrder.getOrderStatus());
        assertEquals("FAILED", failedOrder.getPaymentDetails().getStatus());
        assertEquals("PLACED", result.getOrderStatus());
        assertEquals("PAID", result.getPaymentDetails().getStatus());
        assertEquals("pay_paid", result.getPaymentDetails().getRazorpayPaymentId());
    }

    @Test
    void repeatedVerifiedCallbackIsIdempotentAndCannotReplacePayment() throws Exception {
        Order order = pendingOrder();
        order.setOrderStatus("PLACED");
        order.getPaymentDetails().setStatus("PAID");
        order.getPaymentDetails().setRazorpayPaymentId("pay_paid");
        order.getPaymentDetails().setRazorpayPaymentLinkId("plink_1");
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        Order repeated = orderService.updatePaymentDetails(
                1L, "pay_paid", "plink_1", "1", "paid", "PAID");

        assertSame(order, repeated);
        verify(orderRepository, never()).save(any(Order.class));
        assertThrows(IllegalStateException.class, () -> orderService.updatePaymentDetails(
                1L, "pay_other", "plink_other", "1", "paid", "PAID"));
    }

    private Order pendingOrder() {
        Order order = new Order();
        order.setId(1L);
        order.setOrderStatus("PENDING");
        PaymentDetails details = new PaymentDetails();
        details.setStatus("PENDING");
        details.setRazorpayPaymentLinkId("plink_1");
        details.setRazorpayPaymentLinkReferenceId("1");
        order.setPaymentDetails(details);
        return order;
    }
}
