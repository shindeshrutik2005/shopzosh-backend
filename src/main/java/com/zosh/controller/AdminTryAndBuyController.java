package com.zosh.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.enums.TrialStatus;
import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TrialRefundException;
import com.zosh.exception.UserException;
import com.zosh.model.User;
import com.zosh.request.ApproveTrialRefundRequest;
import com.zosh.request.RecordReturnedProductsRequest;
import com.zosh.request.UpdateTrialStatusRequest;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialNotificationResponse;
import com.zosh.response.TrialRefundResponse;
import com.zosh.response.TrialSummaryResponse;
import com.zosh.service.AdminTryAndBuyService;
import com.zosh.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/try-and-buy")
@RequiredArgsConstructor
public class AdminTryAndBuyController {

    private final AdminTryAndBuyService adminTryAndBuyService;
    private final UserService userService;

    @GetMapping("/summary")
    public ResponseEntity<TrialSummaryResponse> getTrialSummary(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialSummaryResponse summary = adminTryAndBuyService.getTrialSummary();
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/trials")
    public ResponseEntity<Page<TrialBookingResponse>> getTrials(
            @RequestParam(required = false) List<TrialStatus> statuses,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        List<TrialStatus> filterStatuses = statuses != null && !statuses.isEmpty()
                ? statuses
                : List.of(TrialStatus.BOOKED, TrialStatus.OUT_FOR_TRIAL);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "bookingDate"));
        Page<TrialBookingResponse> trials = adminTryAndBuyService.getTrialsByStatus(filterStatuses, pageable);
        return ResponseEntity.ok(trials);
    }

    @GetMapping("/trials/all")
    public ResponseEntity<List<TrialBookingResponse>> getAllTrials(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        List<TrialBookingResponse> trials = adminTryAndBuyService.getAllTrials();
        return ResponseEntity.ok(trials);
    }

    @GetMapping("/trials/{trialBookingId}")
    public ResponseEntity<TrialBookingResponse> getTrialById(
            @PathVariable Long trialBookingId,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = adminTryAndBuyService.getTrialById(trialBookingId);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/{trialBookingId}/status")
    public ResponseEntity<TrialBookingResponse> updateTrialStatus(
            @PathVariable Long trialBookingId,
            @Valid @RequestBody UpdateTrialStatusRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = adminTryAndBuyService.updateTrialStatus(trialBookingId, request);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/{trialBookingId}/returned")
    public ResponseEntity<TrialBookingResponse> recordReturnedProducts(
            @PathVariable Long trialBookingId,
            @Valid @RequestBody RecordReturnedProductsRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = adminTryAndBuyService.recordReturnedProducts(trialBookingId, request);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/{trialBookingId}/complete")
    public ResponseEntity<TrialBookingResponse> completeTrial(
            @PathVariable Long trialBookingId,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = adminTryAndBuyService.completeTrial(trialBookingId);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/{trialBookingId}/refund/approve")
    public ResponseEntity<TrialRefundResponse> approveRefund(
            @PathVariable Long trialBookingId,
            @Valid @RequestBody ApproveTrialRefundRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialRefundException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialRefundResponse refund = adminTryAndBuyService.approveRefund(trialBookingId, request);
        return ResponseEntity.ok(refund);
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<TrialNotificationResponse>> getTrialNotifications(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        List<TrialNotificationResponse> notifications = adminTryAndBuyService.getTrialNotifications();
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/notifications/count")
    public ResponseEntity<Long> getUnreadTrialCount(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        Long count = adminTryAndBuyService.getUnreadTrialCount();
        return ResponseEntity.ok(count);
    }

    @PostMapping("/notifications/{notificationId}/read")
    public ResponseEntity<Void> markNotificationAsRead(
            @PathVariable Long notificationId,
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        adminTryAndBuyService.markNotificationsAsRead(List.of(notificationId));
        return ResponseEntity.ok().build();
    }
}