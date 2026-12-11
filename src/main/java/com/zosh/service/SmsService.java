package com.zosh.service;

public interface SmsService {

    SmsResponse sendSms(String to, String message);

    boolean isConfigured();
}
