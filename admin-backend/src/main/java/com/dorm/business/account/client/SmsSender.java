package com.dorm.business.account.client;

/** Implement only for an actually configured backend SMS supplier. No client-supplied endpoint. */
public interface SmsSender {
    void send(String phone, String purpose, String code);
}
