package com.zosh.service;

import java.util.List;

import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TrialPaymentException;
import com.zosh.exception.TryBagException;
import com.zosh.model.TryBag;
import com.zosh.model.TrialBooking;
import com.zosh.model.User;
import com.zosh.request.AddToTryBagRequest;
import com.zosh.request.TrialCheckoutRequest;
import com.zosh.request.TrialProductPurchaseRequest;
import com.zosh.request.TrialPaymentVerificationRequest;
import com.zosh.response.TryBagResponse;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialPaymentLinkResponse;
import com.zosh.response.TrialPaymentVerificationResponse;

public interface TryAndBuyService {

    TryBagResponse addToTryBag(User user, AddToTryBagRequest request) throws TryBagException;

    TryBagResponse getTryBag(User user) throws TryBagException;

    void removeFromTryBag(User user, Long productId, String size) throws TryBagException;

    void clearTryBag(User user) throws TryBagException;

    TrialPaymentLinkResponse createTrialCheckout(User user, TrialCheckoutRequest request) throws TrialBookingException;

    TrialPaymentVerificationResponse verifyTrialPayment(User user, TrialPaymentVerificationRequest request) throws TrialPaymentException;

    List<TrialBookingResponse> getUserTrials(User user);

    TrialBookingResponse getTrialDetails(User user, String trialId) throws TrialBookingException;

    TrialBookingResponse cancelTrial(User user, String trialId) throws TrialBookingException;

    TrialBookingResponse purchaseTrialProducts(User user, TrialProductPurchaseRequest request) throws TrialBookingException;
}