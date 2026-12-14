package com.dorm.business.account.client;

import java.time.Instant;

public interface SmsStore {
    void reserveSend(String phone, String source);

    void pending(Challenge challenge);

    void activate(Challenge challenge);

    Challenge find(String challengeId);

    void wrong(Challenge challenge);

    boolean consume(Challenge challenge);

    record Challenge(
            String id,
            String phone,
            String purpose,
            Long customerId,
            String hash,
            Instant expiresAt,
            String credentialStamp) {}
}
