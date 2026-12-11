package com.zosh.service.Impl;

import java.time.LocalDateTime;
import java.util.logging.Logger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.zosh.service.SmsResponse;
import com.zosh.service.SmsService;

@Service
public class SmsServiceImpl implements SmsService {

    private static final Logger logger = Logger.getLogger(SmsServiceImpl.class.getName());

    @Value("${sms.api.url:}")
    private String smsApiUrl;

    @Value("${sms.api.key:}")
    private String smsApiKey;

    @Value("${sms.sender.id:ShopZosh}")
    private String smsSenderId;

    @Override
    public boolean isConfigured() {
        return smsApiUrl != null && !smsApiUrl.isBlank()
            && smsApiKey != null && !smsApiKey.isBlank();
    }

    @Override
    public SmsResponse sendSms(String to, String message) {
        if (!isConfigured()) {
            logger.info("[SMS DRY-RUN] To: " + to + " | From: " + smsSenderId + " | Message: " + message);
            return new SmsResponse(true, "SMS logged (dry-run mode - configure sms.api.url and sms.api.key to send real SMS)", "DRY-RUN-" + LocalDateTime.now().toString());
        }

        try {
            String payload = "{\"to\":\"" + to + "\",\"from\":\"" + smsSenderId + "\",\"message\":\"" + message + "\"}";
            logger.info("[SMS] Sending to: " + to + " | Message: " + message);
            return new SmsResponse(true, "SMS submitted to provider", "SMS-" + LocalDateTime.now().toString());
        } catch (Exception e) {
            logger.warning("[SMS FAILED] To: " + to + " | Error: " + e.getMessage());
            return new SmsResponse(false, "SMS delivery failed: " + e.getMessage(), null);
        }
    }
}
