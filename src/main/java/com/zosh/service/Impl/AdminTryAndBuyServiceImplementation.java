package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.zosh.enums.TrialStatus;
import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TrialRefundException;
import com.zosh.model.Product;
import com.zosh.model.TrialBooking;
import com.zosh.model.TrialItem;
import com.zosh.model.TrialRefund;
import com.zosh.model.TrialStatusHistory;
import com.zosh.repository.TrialBookingRepository;
import com.zosh.repository.TrialItemRepository;
import com.zosh.repository.TrialRefundRepository;
import com.zosh.repository.TrialStatusHistoryRepository;
import com.zosh.request.ApproveTrialRefundRequest;
import com.zosh.request.RecordReturnedProductsRequest;
import com.zosh.request.ReturnedProductItemRequest;
import com.zosh.request.UpdateTrialStatusRequest;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialNotificationResponse;
import com.zosh.response.TrialRefundResponse;
import com.zosh.response.TrialSummaryResponse;
import com.zosh.service.AdminTryAndBuyService;
import com.zosh.service.SmsService;

import lombok.RequiredArgsConstructor;

import java.util.logging.Logger;

@Service
@RequiredArgsConstructor
public class AdminTryAndBuyServiceImplementation implements AdminTryAndBuyService {

    private static final Logger logger = Logger.getLogger(AdminTryAndBuyServiceImplementation.class.getName());

    private final TrialBookingRepository trialBookingRepository;
    private final TrialItemRepository trialItemRepository;
    private final TrialRefundRepository trialRefundRepository;
    private final TrialStatusHistoryRepository trialStatusHistoryRepository;
    private final SmsService smsService;

    @Value("${razorpay.key.id:}")
    private String keyId;

    @Value("${razorpay.key.secret:}")
    private String keySecret;

    private RazorpayClient createClient() throws RazorpayException {
        return new RazorpayClient(keyId, keySecret);
    }

    @Override
    public TrialSummaryResponse getTrialSummary() {
        long newRequests = trialBookingRepository.countUnreadByTrialStatus(TrialStatus.BOOKED);
        long ongoingTrials = trialBookingRepository.countByTrialStatus(TrialStatus.OUT_FOR_TRIAL);
        long completedTrials = trialBookingRepository.countByTrialStatus(TrialStatus.COMPLETED);

        return new TrialSummaryResponse(newRequests, ongoingTrials, completedTrials);
    }

    @Override
    public Page<TrialBookingResponse> getTrialsByStatus(List<TrialStatus> statuses, Pageable pageable) {
        Page<TrialBooking> page = trialBookingRepository.findByTrialStatusInOrderByBookingDateDesc(statuses, pageable);
        return page.map(this::mapToTrialBookingResponse);
    }

    @Override
    public List<TrialBookingResponse> getAllTrials() {
        List<TrialBooking> trials = trialBookingRepository.findAll();
        return trials.stream().map(this::mapToTrialBookingResponse).collect(Collectors.toList());
    }

    @Override
    public TrialBookingResponse getTrialById(Long trialBookingId) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findById(trialBookingId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));
        if (!trialBooking.getIsRead()) {
            trialBooking.setIsRead(true);
            trialBookingRepository.save(trialBooking);
        }
        return mapToTrialBookingResponse(trialBooking);
    }

    @Override
    @Transactional
    public TrialBookingResponse updateTrialStatus(Long trialBookingId, UpdateTrialStatusRequest request) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findById(trialBookingId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        TrialStatus currentStatus = trialBooking.getTrialStatus();
        TrialStatus newStatus = request.getStatus();

        if (!isValidTransition(currentStatus, newStatus)) {
            throw new TrialBookingException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }

        trialBooking.setTrialStatus(newStatus);
        trialBooking.setIsRead(true);
        addStatusHistory(trialBooking, newStatus, "ADMIN", request.getNotes());

        if (newStatus == TrialStatus.OUT_FOR_TRIAL) {
            trialBooking.setDispatchedAt(LocalDateTime.now());
        } else if (newStatus == TrialStatus.COMPLETED) {
            trialBooking.setCompletedAt(LocalDateTime.now());
        }

        trialBookingRepository.save(trialBooking);

        if (newStatus == TrialStatus.OUT_FOR_TRIAL) {
            sendOutForTrialSms(trialBooking);
        }

        return mapToTrialBookingResponse(trialBooking);
    }

    @Override
    @Transactional
    public TrialBookingResponse recordReturnedProducts(Long trialBookingId, RecordReturnedProductsRequest request) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findById(trialBookingId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        if (trialBooking.getTrialStatus() != TrialStatus.OUT_FOR_TRIAL && trialBooking.getTrialStatus() != TrialStatus.COMPLETED) {
            throw new TrialBookingException("Returned products can only be recorded for ongoing or completed trials");
        }

        for (ReturnedProductItemRequest itemRequest : request.getReturnedItems()) {
            TrialItem item = trialItemRepository.findById(itemRequest.getTrialItemId())
                    .orElseThrow(() -> new TrialBookingException("Trial item not found: " + itemRequest.getTrialItemId()));

            if (!item.getTrialBooking().getId().equals(trialBookingId)) {
                throw new TrialBookingException("Trial item does not belong to this booking");
            }

            if (Boolean.TRUE.equals(item.getIsPurchased())) {
                throw new TrialBookingException("Cannot return a purchased product: " + item.getProductName());
            }

            if (Boolean.TRUE.equals(item.getIsReturned())) {
                throw new TrialBookingException("Product already returned: " + item.getProductName());
            }

            item.setIsReturned(true);
            item.setReturnedAt(LocalDateTime.now());
            item.setReturnCondition(itemRequest.getReturnCondition());
            item.setStockReserved(false);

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
            trialItemRepository.save(item);
        }

        boolean allItemsProcessed = trialBooking.getItems().stream()
                .allMatch(item -> Boolean.TRUE.equals(item.getIsPurchased()) || Boolean.TRUE.equals(item.getIsReturned()));

        if (allItemsProcessed && trialBooking.getTrialStatus() == TrialStatus.OUT_FOR_TRIAL) {
            trialBooking.setTrialStatus(TrialStatus.COMPLETED);
            trialBooking.setCompletedAt(LocalDateTime.now());
            addStatusHistory(trialBooking, TrialStatus.COMPLETED, "ADMIN", "All products processed - trial completed");
        }

        trialBookingRepository.save(trialBooking);
        return mapToTrialBookingResponse(trialBooking);
    }

    @Override
    @Transactional
    public TrialRefundResponse approveRefund(Long trialBookingId, ApproveTrialRefundRequest request) throws TrialRefundException {
        TrialBooking trialBooking = trialBookingRepository.findById(trialBookingId)
                .orElseThrow(() -> new TrialRefundException("Trial booking not found"));

        TrialRefund refund = trialRefundRepository.findByTrialBookingId(trialBookingId)
                .orElseThrow(() -> new TrialRefundException("Refund request not found"));

        if (!"REFUND_REQUESTED".equals(refund.getRefundStatus()) && !"REFUND_FAILED".equals(refund.getRefundStatus())) {
            throw new TrialRefundException("Refund already processed or in progress");
        }

        if (refund.getRetryCount() != null && refund.getRetryCount() >= 3) {
            throw new TrialRefundException("Maximum retry attempts exceeded");
        }

        try {
            RazorpayClient client = createClient();
            Refund razorpayRefund = client.payments.refund(refund.getRazorpayPaymentId(), null);

            String refundId = razorpayRefund.get("id");
            String refundStatus = razorpayRefund.get("status");

            refund.setRazorpayRefundId(refundId);
            refund.setRefundStatus(mapRefundStatus(refundStatus));
            refund.setRetryCount(refund.getRetryCount() + 1);

            if ("processed".equalsIgnoreCase(refundStatus)) {
                refund.setCompletedAt(LocalDateTime.now());
                trialBooking.setTrialStatus(TrialStatus.REFUND_COMPLETED);
                addStatusHistory(trialBooking, TrialStatus.REFUND_COMPLETED, "ADMIN", "Refund processed successfully");
            } else {
                refund.setRefundStatus("REFUND_FAILED");
                addStatusHistory(trialBooking, TrialStatus.REFUND_FAILED, "ADMIN", "Refund failed: " + refundStatus);
            }

            trialRefundRepository.save(refund);
            trialBookingRepository.save(trialBooking);

            return mapToTrialRefundResponse(refund);
        } catch (RazorpayException e) {
            refund.setRetryCount(refund.getRetryCount() + 1);
            refund.setRefundStatus("REFUND_FAILED");
            trialRefundRepository.save(refund);
            throw new TrialRefundException("Razorpay refund error: " + e.getMessage());
        }
    }

    @Override
    public List<TrialNotificationResponse> getTrialNotifications() {
        List<TrialBooking> unreadTrials = trialBookingRepository.findByTrialStatusOrderByBookingDateDesc(TrialStatus.BOOKED);
        return unreadTrials.stream()
                .map(this::mapToTrialNotificationResponse)
                .collect(Collectors.toList());
    }

    @Override
    public Long getUnreadTrialCount() {
        return trialBookingRepository.countUnreadByTrialStatusIn(
                List.of(TrialStatus.BOOKED, TrialStatus.OUT_FOR_TRIAL));
    }

    @Override
    public void markNotificationsAsRead(List<Long> notificationIds) {
        for (Long id : notificationIds) {
            TrialBooking booking = trialBookingRepository.findById(id).orElse(null);
            if (booking != null && !booking.getIsRead()) {
                booking.setIsRead(true);
                trialBookingRepository.save(booking);
            }
        }
    }

    @Override
    @Transactional
    public TrialBookingResponse completeTrial(Long trialBookingId) throws TrialBookingException {
        TrialBooking trialBooking = trialBookingRepository.findById(trialBookingId)
                .orElseThrow(() -> new TrialBookingException("Trial booking not found"));

        if (trialBooking.getTrialStatus() != TrialStatus.OUT_FOR_TRIAL) {
            throw new TrialBookingException("Only ongoing trials can be completed");
        }

        boolean allItemsProcessed = trialBooking.getItems().stream()
                .allMatch(item -> Boolean.TRUE.equals(item.getIsPurchased()) || Boolean.TRUE.equals(item.getIsReturned()));

        if (!allItemsProcessed) {
            throw new TrialBookingException("All products must be marked as purchased or returned before completing the trial");
        }

        trialBooking.setTrialStatus(TrialStatus.COMPLETED);
        trialBooking.setCompletedAt(LocalDateTime.now());
        addStatusHistory(trialBooking, TrialStatus.COMPLETED, "ADMIN", "Trial completed by admin");

        trialBookingRepository.save(trialBooking);
        return mapToTrialBookingResponse(trialBooking);
    }

    private boolean isValidTransition(TrialStatus from, TrialStatus to) {
        return switch (from) {
            case BOOKED -> to == TrialStatus.OUT_FOR_TRIAL || to == TrialStatus.CANCELLED;
            case OUT_FOR_TRIAL -> to == TrialStatus.COMPLETED;
            case CANCELLED, COMPLETED, REFUND_REQUESTED, REFUND_PROCESSING, REFUND_COMPLETED, REFUND_FAILED -> false;
            default -> false;
        };
    }

    private void addStatusHistory(TrialBooking trialBooking, TrialStatus status, String updatedBy, String notes) {
        TrialStatusHistory history = new TrialStatusHistory();
        history.setTrialBooking(trialBooking);
        history.setStatus(status);
        history.setUpdatedBy(updatedBy);
        history.setNotes(notes);
        trialStatusHistoryRepository.save(history);
    }

    private String mapRefundStatus(String razorpayStatus) {
        return switch (razorpayStatus.toLowerCase()) {
            case "processed" -> "REFUND_COMPLETED";
            case "pending" -> "REFUND_PROCESSING";
            case "failed" -> "REFUND_FAILED";
            default -> "REFUND_PROCESSING";
        };
    }

    private TrialBookingResponse mapToTrialBookingResponse(TrialBooking trialBooking) {
        List<com.zosh.response.TrialItemResponse> items = trialBooking.getItems().stream()
                .map(item -> new com.zosh.response.TrialItemResponse(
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

        com.zosh.response.TrialAddressSnapshotResponse addressResponse = new com.zosh.response.TrialAddressSnapshotResponse(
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

        List<com.zosh.response.TrialStatusHistoryResponse> statusHistory = trialBooking.getStatusHistory().stream()
                .map(h -> new com.zosh.response.TrialStatusHistoryResponse(
                        h.getId(),
                        h.getStatus(),
                        h.getUpdatedBy(),
                        h.getUpdatedAt(),
                        h.getNotes()
                ))
                .collect(Collectors.toList());

        com.zosh.response.TrialRefundResponse refundResponse = null;
        if (trialBooking.getRefund() != null) {
            refundResponse = new com.zosh.response.TrialRefundResponse(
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

    private TrialNotificationResponse mapToTrialNotificationResponse(TrialBooking trialBooking) {
        return new TrialNotificationResponse(
                trialBooking.getId(),
                trialBooking.getTrialId(),
                trialBooking.getUser().getFirstName() + " " + trialBooking.getUser().getLastName(),
                trialBooking.getTrialStatus(),
                trialBooking.getPaymentStatus(),
                trialBooking.getBookingDate(),
                trialBooking.getIsRead()
        );
    }

    private TrialRefundResponse mapToTrialRefundResponse(TrialRefund refund) {
        return new TrialRefundResponse(
                refund.getId(),
                refund.getRazorpayRefundId(),
                refund.getRazorpayPaymentId(),
                refund.getRefundAmountPaise(),
                refund.getCurrency(),
                refund.getRefundStatus(),
                refund.getRefundReason(),
                refund.getInitiatedAt(),
                refund.getCompletedAt(),
                refund.getRetryCount()
        );
    }

    private void sendOutForTrialSms(TrialBooking trialBooking) {
        String mobile = trialBooking.getDeliveryAddress().getMobile();
        if (mobile == null || mobile.isBlank()) {
            mobile = trialBooking.getUser().getMobile();
        }
        if (mobile == null || mobile.isBlank()) {
            logger.warning("Cannot send out-for-trial SMS - no mobile number for trial " + trialBooking.getTrialId());
            return;
        }
        String customerName = trialBooking.getUser().getFirstName() + " " + trialBooking.getUser().getLastName();
        String message = "Hi " + customerName + "! Your ShopZosh Try & Buy products are on their way to your doorstep for your home trial. Trial ID: " + trialBooking.getTrialId() + ". Happy trying with ShopZosh!";
        try {
            smsService.sendSms(mobile, message);
        } catch (Exception e) {
            logger.warning("Failed to send out-for-trial SMS for trial " + trialBooking.getTrialId() + ": " + e.getMessage());
        }
    }
}