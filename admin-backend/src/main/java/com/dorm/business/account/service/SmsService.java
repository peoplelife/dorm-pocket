package com.dorm.business.account.service;

import com.dorm.business.account.client.SmsSender;
import com.dorm.business.account.client.SmsStore;
import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.model.AccountModels;
import com.dorm.business.account.security.Tokens;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
public class SmsService {
    private final SmsStore store;
    private final ObjectProvider<SmsSender> senders;
    private final AuthProperties settings;
    private final Argon2PasswordEncoder hashes =
            Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    public SmsService(SmsStore store, ObjectProvider<SmsSender> senders, AuthProperties settings) {
        this.store = store;
        this.senders = senders;
        this.settings = settings;
    }

    public AccountModels.SmsCodeResult send(
            String phone, String purpose, Long customer, String source) {
        return send(phone, purpose, customer, source, null);
    }

    public AccountModels.SmsCodeResult send(
            String phone, String purpose, Long customer, String source, String credentialStamp) {
        SmsSender sender = senders.getIfAvailable();
        if (sender == null) throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
        store.reserveSend(phone, source);
        String id = UUID.randomUUID().toString(), code = Tokens.code();
        Instant expiry = Instant.now().plusSeconds(settings.getSmsLifetimeSeconds());
        var challenge =
                new SmsStore.Challenge(
                        id, phone, purpose, customer, hashes.encode(code), expiry, credentialStamp);
        store.pending(challenge);
        try {
            sender.send(phone, purpose, code);
        } catch (BusinessException error) {
            throw error;
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
        store.activate(challenge);
        return new AccountModels.SmsCodeResult(id, expiry, settings.getSmsCooldownSeconds());
    }

    public void verify(String id, String phone, String purpose, Long customer, String code) {
        verify(id, phone, purpose, customer, code, null);
    }

    public void verify(
            String id, String phone, String purpose, Long customer, String code,
            String credentialStamp) {
        try {
            UUID.fromString(id);
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
        }
        if (code == null || !code.matches("[0-9]{6}"))
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
        var challenge = store.find(id);
        if (challenge == null
                || !challenge.expiresAt().isAfter(Instant.now())
                || !challenge.phone().equals(phone)
                || !challenge.purpose().equals(purpose)
                || !Objects.equals(challenge.customerId(), customer)
                || !Objects.equals(challenge.credentialStamp(), credentialStamp))
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
        if (!hashes.matches(code, challenge.hash())) {
            store.wrong(challenge);
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
        }
        if (!store.consume(challenge))
            throw BusinessException.of(BusinessFailure.INVALID_VERIFICATION_CODE);
    }
}
