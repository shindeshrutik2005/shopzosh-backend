package com.zosh.service;

import java.time.LocalDateTime;

public class SmsResponse {

    private final boolean success;
    private final String message;
    private final String providerReference;
    private final LocalDateTime sentAt;

    public SmsResponse(boolean success, String message, String providerReference) {
        this.success = success;
        this.message = message;
        this.providerReference = providerReference;
        this.sentAt = LocalDateTime.now();
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
