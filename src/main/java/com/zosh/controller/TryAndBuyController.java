package com.zosh.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.zosh.exception.TrialBookingException;
import com.zosh.exception.TryBagException;
import com.zosh.exception.UserException;
import com.zosh.model.User;
import com.zosh.request.AddToTryBagRequest;
import com.zosh.request.TrialCheckoutRequest;
import com.zosh.request.TrialPaymentVerificationRequest;
import com.zosh.request.TrialProductPurchaseRequest;
import com.zosh.response.TryBagResponse;
import com.zosh.response.TrialBookingResponse;
import com.zosh.response.TrialPaymentLinkResponse;
import com.zosh.response.TrialPaymentVerificationResponse;
import com.zosh.service.TryAndBuyService;
import com.zosh.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/try-and-buy")
@RequiredArgsConstructor
public class TryAndBuyController {

    private final TryAndBuyService tryAndBuyService;
    private final UserService userService;

    @PostMapping("/bag/add")
    public ResponseEntity<TryBagResponse> addToTryBag(
            @Valid @RequestBody AddToTryBagRequest request,
            @RequestHeader("Authorization") String jwt) throws TryBagException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TryBagResponse response = tryAndBuyService.addToTryBag(user, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/bag")
    public ResponseEntity<TryBagResponse> getTryBag(
            @RequestHeader("Authorization") String jwt) throws TryBagException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TryBagResponse response = tryAndBuyService.getTryBag(user);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/bag/{productId}/{size}")
    public ResponseEntity<Void> removeFromTryBag(
            @PathVariable Long productId,
            @PathVariable String size,
            @RequestHeader("Authorization") String jwt) throws TryBagException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        tryAndBuyService.removeFromTryBag(user, productId, size);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/checkout")
    public ResponseEntity<TrialPaymentLinkResponse> createTrialCheckout(
            @Valid @RequestBody TrialCheckoutRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialPaymentLinkResponse response = tryAndBuyService.createTrialCheckout(user, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/payment/verify")
    public ResponseEntity<TrialPaymentVerificationResponse> verifyTrialPayment(
            @Valid @RequestBody TrialPaymentVerificationRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialPaymentVerificationResponse response = tryAndBuyService.verifyTrialPayment(user, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/trials")
    public ResponseEntity<List<TrialBookingResponse>> getUserTrials(
            @RequestHeader("Authorization") String jwt) throws UserException {

        User user = userService.findUserProfileByJwt(jwt);
        List<TrialBookingResponse> trials = tryAndBuyService.getUserTrials(user);
        return ResponseEntity.ok(trials);
    }

    @GetMapping("/trials/{trialId}")
    public ResponseEntity<TrialBookingResponse> getTrialDetails(
            @PathVariable String trialId,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = tryAndBuyService.getTrialDetails(user, trialId);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/{trialId}/cancel")
    public ResponseEntity<TrialBookingResponse> cancelTrial(
            @PathVariable String trialId,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = tryAndBuyService.cancelTrial(user, trialId);
        return ResponseEntity.ok(trial);
    }

    @PostMapping("/trials/purchase")
    public ResponseEntity<TrialBookingResponse> purchaseTrialProducts(
            @Valid @RequestBody TrialProductPurchaseRequest request,
            @RequestHeader("Authorization") String jwt) throws TrialBookingException, UserException {

        User user = userService.findUserProfileByJwt(jwt);
        TrialBookingResponse trial = tryAndBuyService.purchaseTrialProducts(user, request);
        return ResponseEntity.ok(trial);
    }
}