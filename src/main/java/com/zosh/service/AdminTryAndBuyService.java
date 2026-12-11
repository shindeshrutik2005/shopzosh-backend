package com.zosh.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TrialRefundException;
import com.zosh.enums.TrialStatus;
import com.zosh.model.TrialBooking;
import com.zosh.request.ApproveTrialRefundRequest;
import com.zosh.request.RecordReturnedProductsRequest;
import com.zosh.request.UpdateTrialStatusRequest;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialNotificationResponse;
import com.zosh.response.TrialRefundResponse;
import com.zosh.response.TrialSummaryResponse;

public interface AdminTryAndBuyService {

    TrialSummaryResponse getTrialSummary();

    Page<TrialBookingResponse> getTrialsByStatus(List<TrialStatus> statuses, Pageable pageable);

    List<TrialBookingResponse> getAllTrials();

    TrialBookingResponse getTrialById(Long trialBookingId) throws TrialBookingException;

    TrialBookingResponse updateTrialStatus(Long trialBookingId, UpdateTrialStatusRequest request) throws TrialBookingException;

    TrialBookingResponse recordReturnedProducts(Long trialBookingId, RecordReturnedProductsRequest request) throws TrialBookingException;

    TrialRefundResponse approveRefund(Long trialBookingId, ApproveTrialRefundRequest request) throws TrialRefundException;

    List<TrialNotificationResponse> getTrialNotifications();

    Long getUnreadTrialCount();

    void markNotificationsAsRead(List<Long> notificationIds);

    TrialBookingResponse completeTrial(Long trialBookingId) throws TrialBookingException;
}