package com.zosh.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.razorpay.Entity;
import com.razorpay.Payment;
import com.razorpay.PaymentLink;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.zosh.exception.OrderException;
import com.zosh.exception.UserException;
import com.zosh.model.Order;
import com.zosh.model.PaymentDetails;
import com.zosh.model.User;
import com.zosh.service.OrderService;
import com.zosh.service.UserService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final String CURRENCY = "INR";
    private static final String PAID = "PAID";

    private final OrderService orderService;
    private final UserService userService;
    private final String keyId;
    private final String keySecret;
    private final String frontendBaseUrl;

    public PaymentController(
            OrderService orderService,
            UserService userService,
            @Value("${razorpay.key.id:}") String keyId,
            @Value("${razorpay.key.secret:}") String keySecret,
            @Value("${app.frontend.base-url:http://localhost:3000}") String frontendBaseUrl) {
        this.orderService = orderService;
        this.userService = userService;
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @PostMapping("/{orderId}")
    public ResponseEntity<PaymentLinkResponse> createPaymentLink(
            @PathVariable Long orderId,
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        Order order = getOwnedOrder(orderId, user);
        ensurePayable(order);
        ensureTestCredentials();

        long amountPaise = amountInPaise(order);
        String referenceId = String.valueOf(order.getId());

        try {
            RazorpayClient client = createClient();
            PaymentDetails details = order.getPaymentDetails();
            String existingLinkId = details == null
                    ? null
                    : details.getRazorpayPaymentLinkId();

            if (existingLinkId != null && !existingLinkId.isBlank()) {
                PaymentLink existingLink = client.paymentLink.fetch(existingLinkId);
                if (!Objects.equals(existingLinkId, text(existingLink, "id"))) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Razorpay returned a different payment link.");
                }
                validatePaymentLink(existingLink, orderId, amountPaise);
                String existingStatus = text(existingLink, "status");

                if ("created".equalsIgnoreCase(existingStatus)) {
                    return ResponseEntity.ok(toResponse(existingLink));
                }
                if ("paid".equalsIgnoreCase(existingStatus)
                        || "partially_paid".equalsIgnoreCase(existingStatus)) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "This payment link already has a payment in progress or completed.");
                }
            }

            JSONObject customer = new JSONObject()
                    .put("name", customerName(user))
                    .put("email", user.getEmail());
            boolean hasMobile = user.getMobile() != null
                    && !user.getMobile().isBlank();
            if (hasMobile) {
                customer.put("contact", user.getMobile());
            }

            JSONObject notify = new JSONObject()
                    .put("email", true)
                    .put("sms", hasMobile);

            String callbackUrl = frontendBaseUrl.trim().replaceAll("/+$", "")
                    + "/payment/" + orderId;
            JSONObject request = new JSONObject()
                    .put("amount", amountPaise)
                    .put("currency", CURRENCY)
                    .put("accept_partial", false)
                    .put("reference_id", referenceId)
                    .put("description", "Payment for order " + orderId)
                    .put("customer", customer)
                    .put("notify", notify)
                    .put("callback_url", callbackUrl)
                    .put("callback_method", "get");

            PaymentLink paymentLink = client.paymentLink.create(request);
            validatePaymentLink(paymentLink, orderId, amountPaise);
            String paymentLinkId = text(paymentLink, "id");
            String paymentLinkUrl = text(paymentLink, "short_url");
            String paymentLinkStatus = text(paymentLink, "status");

            if (paymentLinkId == null || paymentLinkUrl == null
                    || !"created".equalsIgnoreCase(paymentLinkStatus)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Razorpay did not return a usable payment link.");
            }

            try {
                orderService.savePaymentLinkDetails(
                        orderId, paymentLinkId, referenceId, paymentLinkStatus);
            } catch (OrderException exception) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found.", exception);
            } catch (IllegalStateException exception) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, exception.getMessage(), exception);
            }

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new PaymentLinkResponse(paymentLinkUrl, paymentLinkId));
        } catch (RazorpayException exception) {
            throw providerFailure(exception);
        }
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> verifyPaymentLinkCallback(
            @RequestParam("order_id") Long orderId,
            @RequestParam("razorpay_payment_id") String paymentId,
            @RequestParam("razorpay_payment_link_id") String paymentLinkId,
            @RequestParam("razorpay_payment_link_reference_id") String referenceId,
            @RequestParam("razorpay_payment_link_status") String callbackLinkStatus,
            @RequestParam("razorpay_signature") String signature,
            @RequestHeader("Authorization") String jwt)
            throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        Order order = getOwnedOrder(orderId, user);
        ensureTestCredentials();

        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A cancelled order cannot be paid.");
        }

        PaymentDetails details = order.getPaymentDetails();
        if (details == null
                || !Objects.equals(details.getRazorpayPaymentLinkId(), paymentLinkId)
                || !Objects.equals(details.getRazorpayPaymentLinkReferenceId(), referenceId)
                || !Objects.equals(String.valueOf(orderId), referenceId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The payment link does not belong to this order.");
        }

        JSONObject callback = new JSONObject()
                .put("payment_link_id", paymentLinkId)
                .put("payment_link_reference_id", referenceId)
                .put("payment_link_status", callbackLinkStatus)
                .put("razorpay_payment_id", paymentId)
                .put("razorpay_signature", signature);

        try {
            if (!Utils.verifyPaymentLink(callback, keySecret)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid Razorpay callback signature.");
            }

            if (isPaid(details.getStatus())) {
                if (Objects.equals(details.getRazorpayPaymentId(), paymentId)) {
                    return ResponseEntity.ok(paymentResult(
                            true, "Payment was already verified.", orderId, PAID));
                }
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This order has already been paid using a different payment.");
            }

            RazorpayClient client = createClient();
            PaymentLink paymentLink = client.paymentLink.fetch(paymentLinkId);
            long expectedAmountPaise = amountInPaise(order);
            if (!Objects.equals(paymentLinkId, text(paymentLink, "id"))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Razorpay returned a different payment link.");
            }
            validatePaymentLink(paymentLink, orderId, expectedAmountPaise);

            String fetchedLinkStatus = text(paymentLink, "status");
            if (!Objects.equals(
                    normalized(callbackLinkStatus),
                    normalized(fetchedLinkStatus))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The payment link status does not match the Razorpay callback.");
            }

            Payment payment = client.payments.fetch(paymentId);
            validatePayment(payment, paymentId, paymentLinkId, expectedAmountPaise);

            String paymentStatus = paymentStatus(
                    fetchedLinkStatus,
                    text(payment, "status"),
                    booleanValue(payment, "captured"));
            if (PAID.equals(paymentStatus)
                    && number(paymentLink, "amount_paid") != expectedAmountPaise) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The amount paid does not match this order.");
            }

            try {
                orderService.updatePaymentDetails(
                        orderId,
                        paymentId,
                        paymentLinkId,
                        referenceId,
                        fetchedLinkStatus,
                        paymentStatus);
            } catch (OrderException exception) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found.", exception);
            } catch (IllegalStateException exception) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, exception.getMessage(), exception);
            }

            boolean paid = PAID.equals(paymentStatus);
            String message = paid
                    ? "Payment verified successfully."
                    : "Payment is " + paymentStatus.toLowerCase() + ".";
            return ResponseEntity.ok(paymentResult(
                    paid, message, orderId, paymentStatus));
        } catch (RazorpayException exception) {
            throw providerFailure(exception);
        }
    }

    private Order getOwnedOrder(Long orderId, User user) {
        Order order;
        try {
            order = orderService.findOrderById(orderId);
        } catch (OrderException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Order not found.", exception);
        }
        if (order.getUser() == null
                || !Objects.equals(order.getUser().getId(), user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Order not found.");
        }
        return order;
    }

    private void ensurePayable(Order order) {
        if ("CANCELLED".equalsIgnoreCase(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A cancelled order cannot be paid.");
        }
        if (!"PENDING".equalsIgnoreCase(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only pending orders can start payment.");
        }
        if (order.getPaymentDetails() != null
                && isPaid(order.getPaymentDetails().getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This order has already been paid.");
        }
        if (order.getTotalDiscountedPrice() == null
                || order.getTotalDiscountedPrice() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The order has no payable amount.");
        }
        if (order.getUser() == null || order.getUser().getEmail() == null
                || order.getUser().getEmail().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The order must have a customer email before payment.");
        }
        if (customerName(order.getUser()).isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The order must have a customer name before payment.");
        }
    }

    private long amountInPaise(Order order) {
        Integer payableRupees = order.getTotalDiscountedPrice();
        if (payableRupees == null || payableRupees <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "The order has no payable amount.");
        }
        return BigDecimal.valueOf(payableRupees)
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    private void ensureTestCredentials() {
        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Configure RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET using test-mode credentials.");
        }
        if (!keyId.startsWith("rzp_test_")) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment testing is restricted to Razorpay TEST MODE credentials.");
        }
    }

    private RazorpayClient createClient() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }

    private void validatePaymentLink(
            PaymentLink paymentLink,
            Long orderId,
            long expectedAmountPaise) {
        if (!Objects.equals(String.valueOf(orderId), text(paymentLink, "reference_id"))
                || !CURRENCY.equals(text(paymentLink, "currency"))
                || number(paymentLink, "amount") != expectedAmountPaise) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The Razorpay payment link does not match this order.");
        }
    }

    private void validatePayment(
            Payment payment,
            String paymentId,
            String paymentLinkId,
            long expectedAmountPaise) {
        if (!Objects.equals(paymentId, text(payment, "id"))
                || !CURRENCY.equals(text(payment, "currency"))
                || number(payment, "amount") != expectedAmountPaise) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The Razorpay payment does not match this order.");
        }

        String paymentLinkIdFromPayment = text(payment, "payment_link_id");
        if (paymentLinkIdFromPayment != null
                && !Objects.equals(paymentLinkId, paymentLinkIdFromPayment)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The Razorpay payment is associated with a different payment link.");
        }
    }

    private String customerName(User user) {
        return Stream.of(user.getFirstName(), user.getLastName())
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(" "));
    }

    private PaymentLinkResponse toResponse(PaymentLink paymentLink) {
        String url = text(paymentLink, "short_url");
        String id = text(paymentLink, "id");
        if (url == null || id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Razorpay did not return a usable payment link.");
        }
        return new PaymentLinkResponse(url, id);
    }

    private String text(Entity entity, String field) {
        Object value = entity.toJson().opt(field);
        return value == null || JSONObject.NULL.equals(value)
                ? null
                : String.valueOf(value);
    }

    private long number(Entity entity, String field) {
        Object value = entity.toJson().opt(field);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Razorpay returned an invalid " + field + " value.");
        }
    }

    private boolean booleanValue(Entity entity, String field) {
        Object value = entity.toJson().opt(field);
        return Boolean.TRUE.equals(value)
                || "true".equalsIgnoreCase(String.valueOf(value));
    }

    private String paymentStatus(
            String linkStatus,
            String providerPaymentStatus,
            boolean captured) {
        if ("paid".equalsIgnoreCase(linkStatus)
                && (captured || "captured".equalsIgnoreCase(providerPaymentStatus))) {
            return PAID;
        }
        if ("cancelled".equalsIgnoreCase(linkStatus)) {
            return "CANCELLED";
        }
        if ("expired".equalsIgnoreCase(linkStatus)) {
            return "EXPIRED";
        }
        if ("failed".equalsIgnoreCase(providerPaymentStatus)) {
            return "FAILED";
        }
        return "PENDING";
    }

    private boolean isPaid(String status) {
        return PAID.equalsIgnoreCase(status)
                || "COMPLETED".equalsIgnoreCase(status)
                || "SUCCESS".equalsIgnoreCase(status);
    }

    private String normalized(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private Map<String, Object> paymentResult(
            boolean success,
            String message,
            Long orderId,
            String paymentStatus) {
        return Map.of(
                "success", success,
                "message", message,
                "orderId", orderId,
                "paymentStatus", paymentStatus);
    }

    private ResponseStatusException providerFailure(RazorpayException exception) {
        String razorpayMessage = exception.getMessage();
        String detail = razorpayMessage != null && !razorpayMessage.isBlank()
                ? razorpayMessage
                : "Razorpay could not process the payment request.";
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Razorpay payment error: " + detail,
                exception);
    }
}
