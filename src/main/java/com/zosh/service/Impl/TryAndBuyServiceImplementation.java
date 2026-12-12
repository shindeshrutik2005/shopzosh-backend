package com.zosh.service.Impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.razorpay.Payment;
import com.razorpay.PaymentLink;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.zosh.enums.TrialStatus;
import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TrialPaymentException;
import com.zosh.exception.TryBagException;
import com.zosh.model.Address;
import com.zosh.model.Order;
import com.zosh.model.Product;
import com.zosh.model.TrialAddressSnapshot;
import com.zosh.model.TrialBooking;
import com.zosh.model.TrialItem;
import com.zosh.model.TrialPayment;
import com.zosh.model.TrialRefund;
import com.zosh.model.TrialStatusHistory;
import com.zosh.model.TryBag;
import com.zosh.model.TryBagItem;
import com.zosh.model.User;
import com.zosh.repository.AddressRepository;
import com.zosh.repository.OrderRepository;
import com.zosh.repository.ProductRepository;
import com.zosh.repository.TrialBookingRepository;
import com.zosh.repository.TrialItemRepository;
import com.zosh.repository.TrialPaymentRepository;
import com.zosh.repository.TrialStatusHistoryRepository;
import com.zosh.repository.TryBagItemRepository;
import com.zosh.repository.TryBagRepository;
import com.zosh.request.AddToTryBagRequest;
import com.zosh.request.TrialCheckoutRequest;
import com.zosh.request.TrialPaymentVerificationRequest;
import com.zosh.request.TrialProductPurchaseRequest;
import com.zosh.response.TryBagItemResponse;
import com.zosh.response.TryBagResponse;
import com.zosh.response.TrialAddressSnapshotResponse;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialItemResponse;
import com.zosh.response.TrialPaymentLinkResponse;
import com.zosh.response.TrialPaymentVerificationResponse;
import com.zosh.response.TrialRefundResponse;
import com.zosh.response.TrialStatusHistoryResponse;
import com.zosh.service.CartService;
import com.zosh.service.OrderService;
import com.zosh.service.SmsService;
import com.zosh.service.TryAndBuyService;
import com.zosh.service.UserService;

import jakarta.persistence.EntityNotFoundException;
import java.util.logging.Logger;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TryAndBuyServiceImplementation implements TryAndBuyService {

    private static final Logger logger = Logger.getLogger(TryAndBuyServiceImplementation.class.getName());

    private static final String CURRENCY = "INR";
    private static final String PAID = "PAID";
    private static final int TRIAL_FEE_RUPEES = 50;
    private static final int MAX_TRIAL_PRODUCTS = 5;

    private final TryBagRepository tryBagRepository;
    private final TryBagItemRepository tryBagItemRepository;
    private final ProductRepository productRepository;
    private final TrialBookingRepository trialBookingRepository;
    private final TrialItemRepository trialItemRepository;
    private final TrialPaymentRepository trialPaymentRepository;
    private final TrialStatusHistoryRepository trialStatusHistoryRepository;
    private final UserService userService;
    private final SmsService smsService;
    private final CartService cartService;
    private final OrderService orderService;
    private final AddressRepository addressRepository;

    @Value("${razorpay.key.id:}")
    private String keyId;

    @Value("${razorpay.key.secret:}")
    private String keySecret;

    @Value("${app.frontend.base-url:http://localhost:3001}")
    private String frontendBaseUrl;

    private RazorpayClient createClient() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }

    private void ensureTestCredentials() {
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            throw new TrialPaymentException("Configure RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET using test-mode credentials.");
        }
        if (!keyId.startsWith("rzp_test_")) {
            throw new TrialPaymentException("Payment testing is restricted to Razorpay TEST MODE credentials.");
        }
    }

    private long amountInPaise(int rupees) {
        return BigDecimal.valueOf(rupees)
                .setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact();
    }

    @Override
    @Transactional
    public TryBagResponse addToTryBag(User user, AddToTryBagRequest request) throws TryBagException {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new TryBagException("Product not found"));

        if (!isSizeAvailable(product, request.getSize())) {
            throw new TryBagException("Selected size is not available");
        }

        TryBag tryBag = tryBagRepository.findByUserId(user.getId());
        if (tryBag == null) {
            tryBag = new TryBag();
            tryBag.setUser(user);
            tryBag = tryBagRepository.save(tryBag);
        }

        tryBagItemRepository.findByTryBagIdAndProductIdAndSize(tryBag.getId(), product.getId(), request.getSize())
                .ifPresent(item -> {
                    throw new TryBagException("Product with this size is already in your Try Bag");
                });

        Integer maxGroup = tryBagItemRepository.findMaxGroupNumberByTryBagId(tryBag.getId());
        Integer groupNumber = 0;
        if (maxGroup != null) {
            List<TryBagItem> itemsInLastGroup = tryBagItemRepository.findByTryBagIdAndGroupNumber(tryBag.getId(), maxGroup);
            if (itemsInLastGroup.size() >= MAX_TRIAL_PRODUCTS) {
                groupNumber = maxGroup + 1;
            } else {
                groupNumber = maxGroup;
            }
        }

        TryBagItem item = new TryBagItem();
        item.setTryBag(tryBag);
        item.setProduct(product);
        item.setSize(request.getSize());
        item.setGroupNumber(groupNumber);
        tryBagItemRepository.save(item);

        tryBag.getItems().add(item);

        return mapToTryBagResponse(tryBag);
    }

    @Override
    public TryBagResponse getTryBag(User user) throws TryBagException {
        TryBag tryBag = tryBagRepository.findByUserId(user.getId());
        if (tryBag == null) {
            tryBag = new TryBag();
            tryBag.setUser(user);
            tryBag = tryBagRepository.save(tryBag);
        }
        return mapToTryBagResponse(tryBag);
    }

    @Override
    @Transactional
    public void removeFromTryBag(User user, Long productId, String size) throws TryBagException {
        TryBag tryBag = tryBagRepository.findByUserId(user.getId());
        if (tryBag == null) {
            throw new TryBagException("Try Bag not found");
        }
        tryBagItemRepository.deleteByTryBagIdAndProductIdAndSize(tryBag.getId(), productId, size);
    }

    @Override
    @Transactional
    public void clearTryBag(User user) throws TryBagException {
        TryBag tryBag = tryBagRepository.findByUserId(user.getId());
        if (tryBag != null) {
            tryBagItemRepository.deleteByTryBagId(tryBag.getId());
        }
    }

    @Override
    @Transactional
    public TrialPaymentLinkResponse createTrialCheckout(User user, TrialCheckoutRequest request) throws TrialBookingException {
        ensureTestCredentials();

        // Reconcile existing pending payment before attempting another payment
        TrialBooking existingPending = trialBookingRepository.findFirstByUserIdAndPaymentStatusOrderByBookingDateDesc(
                user.getId(), "PENDING"
        ).orElse(null);
        if (existingPending != null) {
            TrialPayment existingPayment = trialPaymentRepository.findByTrialBookingId(existingPending.getId())
                    .orElse(null);
            if (existingPayment != null && existingPayment.getRazorpayPaymentLinkId() != null) {
                return new TrialPaymentLinkResponse(
                        existingPayment.getRazorpayPaymentLinkUrl(),
                        existingPayment.getRazorpayPaymentLinkId()
                    );
            }
        }

        if (request.getProductIds().size() != MAX_TRIAL_PRODUCTS || request.getSizes().size() != MAX_TRIAL_PRODUCTS) {
            throw new TrialBookingException("Exactly 5 products must be selected for trial");
        }

        List<Long> productIds = request.getProductIds();
        List<String> sizes = request.getSizes();

        for (int i = 0; i < MAX_TRIAL_PRODUCTS; i++) {
            Long productId = productIds.get(i);
            String size = sizes.get(i);

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new TrialBookingException("Product not found: " + productId));

            if (!isSizeAvailable(product, size)) {
                throw new TrialBookingException("Size not available for product: " + product.getTitle());
            }
        }

        TrialBooking trialBooking = new TrialBooking();
        trialBooking.setUser(user);

        TrialAddressSnapshot addressSnapshot = new TrialAddressSnapshot();
        addressSnapshot.setFullName(request.getDeliveryAddress().getFullName());
        addressSnapshot.setEmail(request.getDeliveryAddress().getEmail());
        addressSnapshot.setMobile(request.getDeliveryAddress().getMobile());
        addressSnapshot.setStreetAddress(request.getDeliveryAddress().getStreetAddress());
        addressSnapshot.setCity(request.getDeliveryAddress().getCity());
        addressSnapshot.setState(request.getDeliveryAddress().getState());
        addressSnapshot.setZipCode(request.getDeliveryAddress().getZipCode());
        addressSnapshot.setLandmark(request.getDeliveryAddress().getLandmark());
        addressSnapshot.setDeliveryInstructions(request.getDeliveryAddress().getDeliveryInstructions());
        trialBooking.setDeliveryAddress(addressSnapshot);
        trialBooking.setTrialFee(TRIAL_FEE_RUPEES);

        for (int i = 0; i < MAX_TRIAL_PRODUCTS; i++) {
            Long productId = productIds.get(i);
            String size = sizes.get(i);

            Product product = productRepository.findById(productId).get();

            TrialItem item = new TrialItem();
            item.setTrialBooking(trialBooking);
            item.setProduct(product);
            item.setSize(size);
            item.setColor(product.getColor());
            item.setProductName(product.getTitle());
            item.setProductBrand(product.getBrand());
            item.setProductImageUrl(product.getImageUrl());
            item.setDiscountedPrice(product.getDiscountedPrice());
            trialBooking.getItems().add(item);
        }

        trialBooking = trialBookingRepository.save(trialBooking);

        addStatusHistory(trialBooking, TrialStatus.BOOKED, "SYSTEM", "Trial booked");

        RazorpayClient client;
        try {
            client = createClient();
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Failed to create Razorpay client: " + e.getMessage());
        }
        long amountPaise = amountInPaise(TRIAL_FEE_RUPEES);
        String referenceId = trialBooking.getTrialId();

        JSONObject customer = new JSONObject()
                .put("name", user.getFirstName() + " " + user.getLastName())
                .put("email", user.getEmail());
        if (user.getMobile() != null && !user.getMobile().isBlank()) {
            customer.put("contact", user.getMobile());
        }

        JSONObject notify = new JSONObject()
                .put("email", true)
                .put("sms", user.getMobile() != null && !user.getMobile().isBlank());

        String callbackUrl = frontendBaseUrl.trim().replaceAll("/+$", "")
                + "/trial/payment/" + trialBooking.getTrialId();

        JSONObject requestJson = new JSONObject()
                .put("amount", amountPaise)
                .put("currency", CURRENCY)
                .put("accept_partial", false)
                .put("reference_id", referenceId)
                .put("description", "Trial booking fee for " + trialBooking.getTrialId())
                .put("customer", customer)
                .put("notify", notify)
                .put("callback_url", callbackUrl)
                .put("callback_method", "get");

        PaymentLink paymentLink;
        try {
            paymentLink = client.paymentLink.create(requestJson);
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Failed to create Razorpay payment link: " + e.getMessage());
        }
        validatePaymentLink(paymentLink, referenceId, amountPaise);

        String paymentLinkId = paymentLink.toJson().optString("id");
        String paymentLinkUrl = paymentLink.toJson().optString("short_url");
        String paymentLinkStatus = paymentLink.toJson().optString("status");

        if (paymentLinkId == null || paymentLinkUrl == null || !"created".equalsIgnoreCase(paymentLinkStatus)) {
            throw new TrialPaymentException("Razorpay did not return a usable payment link.");
        }

        TrialPayment payment = new TrialPayment();
        payment.setTrialBooking(trialBooking);
        payment.setRazorpayOrderId(paymentLinkId);
        payment.setRazorpayPaymentLinkId(paymentLinkId);
        payment.setRazorpayPaymentLinkReferenceId(referenceId);
        payment.setRazorpayPaymentLinkStatus(paymentLinkStatus);
        payment.setRazorpayPaymentLinkUrl(paymentLinkUrl);
        payment.setAmountPaise(amountPaise);
        payment.setCurrency(CURRENCY);
        payment.setPaymentStatus("PENDING");
        trialPaymentRepository.save(payment);

        trialBooking.setRazorpayPaymentLinkId(paymentLinkId);
        trialBooking.setRazorpayPaymentLinkReferenceId(referenceId);
        trialBooking.setRazorpayPaymentLinkStatus(paymentLinkStatus);
        trialBookingRepository.save(trialBooking);

        return new TrialPaymentLinkResponse(paymentLinkUrl, paymentLinkId);
    }

    @Override
    @Transactional
    public TrialPaymentVerificationResponse verifyTrialPayment(User user, TrialPaymentVerificationRequest request) throws TrialPaymentException {
        ensureTestCredentials();

        TrialBooking trialBooking = trialBookingRepository.findByTrialId(request.getRazorpayPaymentLinkReferenceId())
                .orElseThrow(() -> new TrialPaymentException("Trial booking not found"));

        if (!trialBooking.getUser().getId().equals(user.getId())) {
            throw new TrialPaymentException("Unauthorized access to trial booking");
        }

        TrialPayment payment = trialPaymentRepository.findByTrialBookingId(trialBooking.getId())
                .orElseThrow(() -> new TrialPaymentException("Payment record not found"));

        if (Boolean.TRUE.equals(payment.getVerified())) {
            if (payment.getRazorpayPaymentId() != null && payment.getRazorpayPaymentId().equals(request.getRazorpayPaymentId())) {
                return new TrialPaymentVerificationResponse(true, "Payment was already verified.", trialBooking.getId(), trialBooking.getTrialId(), payment.getPaymentStatus());
            }
            throw new TrialPaymentException("This trial has already been paid using a different payment.");
        }

        JSONObject callback = new JSONObject()
                .put("payment_link_id", request.getRazorpayPaymentLinkId())
                .put("payment_link_reference_id", request.getRazorpayPaymentLinkReferenceId())
                .put("payment_link_status", request.getRazorpayPaymentLinkStatus())
                .put("razorpay_payment_id", request.getRazorpayPaymentId())
                .put("razorpay_signature", request.getRazorpaySignature());

        boolean signatureValid;
        try {
            signatureValid = Utils.verifyPaymentLink(callback, keySecret);
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Invalid Razorpay callback signature: " + e.getMessage());
        }
        if (!signatureValid) {
            throw new TrialPaymentException("Invalid Razorpay callback signature.");
        }

        RazorpayClient client;
        try {
            client = createClient();
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Failed to create Razorpay client: " + e.getMessage());
        }

        PaymentLink paymentLink;
        try {
            paymentLink = client.paymentLink.fetch(request.getRazorpayPaymentLinkId());
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Failed to fetch payment link: " + e.getMessage());
        }
        long expectedAmountPaise = amountInPaise(TRIAL_FEE_RUPEES);
        validatePaymentLink(paymentLink, request.getRazorpayPaymentLinkReferenceId(), expectedAmountPaise);

        String fetchedLinkStatus = paymentLink.toJson().optString("status");
        if (!normalized(fetchedLinkStatus).equals(normalized(request.getRazorpayPaymentLinkStatus()))) {
            throw new TrialPaymentException("The payment link status does not match the Razorpay callback.");
        }

        Payment razorpayPayment;
        try {
            razorpayPayment = client.payments.fetch(request.getRazorpayPaymentId());
        } catch (RazorpayException e) {
            throw new TrialPaymentException("Failed to fetch payment: " + e.getMessage());
        }
        validatePayment(razorpayPayment, request.getRazorpayPaymentId(), request.getRazorpayPaymentLinkId(), expectedAmountPaise);

        String paymentStatus = paymentStatus(fetchedLinkStatus, razorpayPayment.toJson().optString("status"), razorpayPayment.toJson().optBoolean("captured"));
        if (PAID.equals(paymentStatus) && paymentLink.toJson().optLong("amount_paid") != expectedAmountPaise) {
            throw new TrialPaymentException("The amount paid does not match this trial booking.");
        }

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpayPaymentLinkStatus(fetchedLinkStatus);
        payment.setPaymentStatus(paymentStatus);
        payment.setVerified(true);
        payment.setVerifiedAt(LocalDateTime.now());
        trialPaymentRepository.save(payment);

        trialBooking.setRazorpayPaymentId(request.getRazorpayPaymentId());
        trialBooking.setRazorpayPaymentLinkStatus(fetchedLinkStatus);
        trialBooking.setPaymentStatus(paymentStatus);

        if (PAID.equals(paymentStatus)) {
            trialBooking.setTrialStatus(TrialStatus.BOOKED);
            reserveStockForTrial(trialBooking);
            addStatusHistory(trialBooking, TrialStatus.BOOKED, "SYSTEM", "Payment verified, trial confirmed");
        } else {
            addStatusHistory(trialBooking, TrialStatus.CANCELLED, "SYSTEM", "Payment failed: " + paymentStatus);
        }

        trialBookingRepository.save(trialBooking);

        if (PAID.equals(paymentStatus)) {
            sendTrialConfirmationSms(trialBooking);

            // Remove only the successfully booked group's items from Try Bag
            try {
                TryBag tryBag = tryBagRepository.findByUserId(user.getId());
                if (tryBag != null) {
                    List<TrialItem> trialItems = trialBooking.getItems();
                    if (trialItems != null) {
                        for (TrialItem trialItem : trialItems) {
                            tryBagItemRepository.deleteByTryBagIdAndProductIdAndSize(
                                tryBag.getId(),
                                trialItem.getProduct().getId(),
                                trialItem.getSize()
                            );
                        }
                    }
                }
            } catch (Exception e) {
                logger.warning("Failed to remove booked group items from Try Bag: " + e.getMessage());
                // Do not fail payment verification if Try Bag cleanup fails
            }
        }

        return new TrialPaymentVerificationResponse(true, "Payment verified successfully.", trialBooking.getId(), trialBooking.getTrialId(), paymentStatus);
    }

    @Override
    public List<TrialBookingResponse> getUserTrials(User user) {
        List<TrialBooking> trials = trialBookingRepository.findByUserIdOrderByBookingDateDesc(user.getId());
        return trials.stream().map(this::mapToTrialBookingResponse).collect(Collectors.toList());
    }

    @Override
    public TrialBookingResponse getTrialDetails(User user, String trialId) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findByTrialId(trialId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        if (!trialBooking.getUser().getId().equals(user.getId())) {
            throw new TrialBookingException("Unauthorized access to trial booking");
        }

        return mapToTrialBookingResponse(trialBooking);
    }

    @Override
    @Transactional
    public TrialBookingResponse cancelTrial(User user, String trialId) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findByTrialId(trialId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        if (!trialBooking.getUser().getId().equals(user.getId())) {
            throw new TrialBookingException("Unauthorized access to trial booking");
        }

        if (trialBooking.getTrialStatus() != TrialStatus.BOOKED) {
            throw new TrialBookingException("Trial can only be cancelled before dispatch");
        }

        trialBooking.setTrialStatus(TrialStatus.CANCELLED);
        trialBooking.setCancelledAt(LocalDateTime.now());
        releaseReservedStock(trialBooking);
        addStatusHistory(trialBooking, TrialStatus.CANCELLED, user.getEmail(), "Cancelled by customer");

        if (PAID.equalsIgnoreCase(trialBooking.getPaymentStatus())) {
            TrialRefund refund = new TrialRefund();
            refund.setTrialBooking(trialBooking);
            refund.setRazorpayPaymentId(trialBooking.getRazorpayPaymentId());
            refund.setRefundAmountPaise(amountInPaise(TRIAL_FEE_RUPEES));
            refund.setCurrency(CURRENCY);
            refund.setRefundStatus("REFUND_REQUESTED");
            refund.setRefundReason("Trial cancelled by customer before dispatch");
            // Save refund - will be processed by admin
        }

        trialBookingRepository.save(trialBooking);

        return mapToTrialBookingResponse(trialBooking);
    }

    @Override
    @Transactional
    public TrialBookingResponse purchaseTrialProducts(User user, TrialProductPurchaseRequest request) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findById(request.getTrialBookingId())
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        if (!trialBooking.getUser().getId().equals(user.getId())) {
            throw new TrialBookingException("Unauthorized access to trial booking");
        }

        if (trialBooking.getTrialStatus() != TrialStatus.OUT_FOR_TRIAL) {
            throw new TrialBookingException("Products can only be purchased during trial period");
        }

        List<TrialItem> itemsToPurchase = new ArrayList<>();
        for (Long itemId : request.getTrialItemIds()) {
            TrialItem item = trialBooking.getItems().stream()
                    .filter(i -> i.getId().equals(itemId))
                    .findFirst()
                    .orElseThrow(() -> new TrialBookingException("Trial item not found: " + itemId));

            if (Boolean.TRUE.equals(item.getIsPurchased())) {
                throw new TrialBookingException("Product already purchased: " + item.getProductName());
            }

            itemsToPurchase.add(item);
        }

        Address shippingAddress = new Address();
        String[] nameParts = trialBooking.getDeliveryAddress().getFullName().split(" ", 2);
        shippingAddress.setFirstName(nameParts[0]);
        shippingAddress.setLastName(nameParts.length > 1 ? nameParts[1] : "");
        shippingAddress.setMobile(trialBooking.getDeliveryAddress().getMobile());
        shippingAddress.setStreetAddress(trialBooking.getDeliveryAddress().getStreetAddress());
        shippingAddress.setCity(trialBooking.getDeliveryAddress().getCity());
        shippingAddress.setState(trialBooking.getDeliveryAddress().getState());
        shippingAddress.setZipCode(trialBooking.getDeliveryAddress().getZipCode());

        Order purchaseOrder = orderService.createOrder(user, shippingAddress);

        for (TrialItem item : itemsToPurchase) {
            item.setIsPurchased(true);
            item.setStockReserved(false);
            trialItemRepository.save(item);
        }

        trialBookingRepository.save(trialBooking);

        return mapToTrialBookingResponse(trialBooking);
    }

    private TryBagResponse mapToTryBagResponse(TryBag tryBag) {
        List<TryBagItemResponse> items = tryBag.getItems().stream()
                .map(item -> {
                    Product product = item.getProduct();
                    int stockQuantity = 0;
                    if (product.getSize() != null) {
                        for (com.zosh.model.Size size : product.getSize()) {
                            if (size.getName().equals(item.getSize())) {
                                stockQuantity = size.getQuantity();
                                break;
                            }
                        }
                    } else {
                        stockQuantity = product.getQuantity();
                    }

                    int discountPercentage = 0;
                    if (product.getPrice() != null && product.getPrice() > 0 && product.getDiscountedPrice() != null) {
                        discountPercentage = (int) Math.round(((product.getPrice() - product.getDiscountedPrice()) * 100.0) / product.getPrice());
                    }

                    return new TryBagItemResponse(
                            item.getId(),
                            product.getId(),
                            product.getTitle(),
                            product.getBrand(),
                            product.getImageUrl(),
                            product.getPrice(),
                            product.getDiscountedPrice(),
                            discountPercentage,
                            item.getSize(),
                            product.getColor(),
                            stockQuantity,
                            item.getCreatedAt(),
                            item.getGroupNumber()
                    );
                })
                .collect(Collectors.toList());

        return new TryBagResponse(tryBag.getId(), items, items.size());
    }

    private TrialBookingResponse mapToTrialBookingResponse(TrialBooking trialBooking) {
        List<TrialItemResponse> items = trialBooking.getItems().stream()
                .map(item -> new TrialItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProductName(),
                        item.getProductBrand(),
                        item.getProductImageUrl(),
                        item.getDiscountedPrice(),
                        item.getSize(),
                        item.getColor(),
                        item.getIsPurchased(),
                        item.getIsReturned(),
                        item.getReturnedAt(),
                        item.getReturnCondition(),
                        item.getStockReserved()
                ))
                .collect(Collectors.toList());

        TrialAddressSnapshotResponse addressResponse = new TrialAddressSnapshotResponse(
                trialBooking.getDeliveryAddress().getFullName(),
                trialBooking.getDeliveryAddress().getEmail(),
                trialBooking.getDeliveryAddress().getMobile(),
                trialBooking.getDeliveryAddress().getStreetAddress(),
                trialBooking.getDeliveryAddress().getCity(),
                trialBooking.getDeliveryAddress().getState(),
                trialBooking.getDeliveryAddress().getZipCode(),
                trialBooking.getDeliveryAddress().getLandmark(),
                trialBooking.getDeliveryAddress().getDeliveryInstructions()
        );

        List<TrialStatusHistoryResponse> statusHistory = trialBooking.getStatusHistory().stream()
                .map(h -> new TrialStatusHistoryResponse(
                        h.getId(),
                        h.getStatus(),
                        h.getUpdatedBy(),
                        h.getUpdatedAt(),
                        h.getNotes()
                ))
                .collect(Collectors.toList());

        TrialRefundResponse refundResponse = null;
        if (trialBooking.getRefund() != null) {
            refundResponse = new TrialRefundResponse(
                    trialBooking.getRefund().getId(),
                    trialBooking.getRefund().getRazorpayRefundId(),
                    trialBooking.getRefund().getRazorpayPaymentId(),
                    trialBooking.getRefund().getRefundAmountPaise(),
                    trialBooking.getRefund().getCurrency(),
                    trialBooking.getRefund().getRefundStatus(),
                    trialBooking.getRefund().getRefundReason(),
                    trialBooking.getRefund().getInitiatedAt(),
                    trialBooking.getRefund().getCompletedAt(),
                    trialBooking.getRefund().getRetryCount()
            );
        }

        return new TrialBookingResponse(
                trialBooking.getId(),
                trialBooking.getTrialId(),
                trialBooking.getUser().getId(),
                trialBooking.getUser().getFirstName() + " " + trialBooking.getUser().getLastName(),
                trialBooking.getUser().getEmail(),
                trialBooking.getUser().getMobile(),
                items,
                addressResponse,
                trialBooking.getTrialFee(),
                trialBooking.getTrialStatus(),
                trialBooking.getPaymentStatus(),
                trialBooking.getRazorpayOrderId(),
                trialBooking.getRazorpayPaymentId(),
                trialBooking.getRazorpayPaymentLinkId(),
                trialBooking.getRazorpayPaymentLinkReferenceId(),
                trialBooking.getRazorpayPaymentLinkStatus(),
                trialBooking.getBookingDate(),
                trialBooking.getDispatchedAt(),
                trialBooking.getCompletedAt(),
                trialBooking.getCancelledAt(),
                trialBooking.getIsRead(),
                statusHistory,
                refundResponse
        );
    }

    private boolean isSizeAvailable(Product product, String size) {
        if (product.getSize() == null || product.getSize().isEmpty()) {
            return product.getQuantity() != null && product.getQuantity() > 0;
        }
        return product.getSize().stream()
                .filter(s -> s.getName().equals(size))
                .findFirst()
                .map(s -> s.getQuantity() > 0)
                .orElse(false);
    }

    private void reserveStockForTrial(TrialBooking trialBooking) {
        for (TrialItem item : trialBooking.getItems()) {
            Product product = item.getProduct();
            if (product.getSize() != null && !product.getSize().isEmpty()) {
                for (com.zosh.model.Size size : product.getSize()) {
                    if (size.getName().equals(item.getSize())) {
                        if (size.getQuantity() > 0) {
                            size.setQuantity(size.getQuantity() - 1);
                            item.setStockReserved(true);
                        }
                        break;
                    }
                }
            } else {
                if (product.getQuantity() != null && product.getQuantity() > 0) {
                    product.setQuantity(product.getQuantity() - 1);
                    item.setStockReserved(true);
                }
            }
            productRepository.save(product);
            trialItemRepository.save(item);
        }
    }

    private void releaseReservedStock(TrialBooking trialBooking) {
        for (TrialItem item : trialBooking.getItems()) {
            if (Boolean.TRUE.equals(item.getStockReserved())) {
                Product product = item.getProduct();
                if (product.getSize() != null && !product.getSize().isEmpty()) {
                    for (com.zosh.model.Size size : product.getSize()) {
                        if (size.getName().equals(item.getSize())) {
                            size.setQuantity(size.getQuantity() + 1);
                            break;
                        }
                    }
                } else {
                    product.setQuantity(product.getQuantity() + 1);
                }
                productRepository.save(product);
                item.setStockReserved(false);
                trialItemRepository.save(item);
            }
        }
    }

    private void addStatusHistory(TrialBooking trialBooking, TrialStatus status, String updatedBy, String notes) {
        TrialStatusHistory history = new TrialStatusHistory();
        history.setTrialBooking(trialBooking);
        history.setStatus(status);
        history.setUpdatedBy(updatedBy);
        history.setNotes(notes);
        trialStatusHistoryRepository.save(history);
    }

    private void validatePaymentLink(PaymentLink paymentLink, String referenceId, long expectedAmountPaise) {
        if (!referenceId.equals(paymentLink.toJson().optString("reference_id"))
                || !CURRENCY.equals(paymentLink.toJson().optString("currency"))
                || paymentLink.toJson().optLong("amount") != expectedAmountPaise) {
            throw new TrialPaymentException("The Razorpay payment link does not match this trial booking.");
        }
    }

    private void validatePayment(Payment payment, String paymentId, String paymentLinkId, long expectedAmountPaise) {
        if (!paymentId.equals(payment.toJson().optString("id"))
                || !CURRENCY.equals(payment.toJson().optString("currency"))
                || payment.toJson().optLong("amount") != expectedAmountPaise) {
            throw new TrialPaymentException("The Razorpay payment does not match this trial booking.");
        }

        String paymentLinkIdFromPayment = payment.toJson().optString("payment_link_id");
        if (paymentLinkIdFromPayment != null && !paymentLinkIdFromPayment.isBlank()
                && !paymentLinkId.equals(paymentLinkIdFromPayment)) {
            throw new TrialPaymentException("The Razorpay payment is associated with a different payment link.");
        }
    }

    private String paymentStatus(String linkStatus, String providerPaymentStatus, boolean captured) {
        if ("paid".equalsIgnoreCase(linkStatus) && (captured || "captured".equalsIgnoreCase(providerPaymentStatus))) {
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

    private String normalized(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private void sendTrialConfirmationSms(TrialBooking trialBooking) {
        String mobile = trialBooking.getDeliveryAddress().getMobile();
        if (mobile == null || mobile.isBlank()) {
            mobile = trialBooking.getUser().getMobile();
        }
        if (mobile == null || mobile.isBlank()) {
            logger.warning("Cannot send trial confirmation SMS - no mobile number for trial " + trialBooking.getTrialId());
            return;
        }
        String customerName = trialBooking.getUser().getFirstName() + " " + trialBooking.getUser().getLastName();
        String message = "Hi " + customerName + "! Your ShopZosh Try & Buy booking is confirmed. Your 5 selected styles will be delivered to your doorstep for a home trial. Trial ID: " + trialBooking.getTrialId() + ". Thank you for choosing ShopZosh!";
        try {
            smsService.sendSms(mobile, message);
        } catch (Exception e) {
            logger.warning("Failed to send trial confirmation SMS for trial " + trialBooking.getTrialId() + ": " + e.getMessage());
        }
    }
}