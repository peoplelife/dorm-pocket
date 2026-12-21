package com.dorm.business.account.config;

import jakarta.validation.constraints.Min;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/** App auth defaults are deployment settings, separate from template JWT configuration. */
@Component
@Validated
@ConfigurationProperties(prefix = "dorm.app.auth")
public class AuthProperties {
    @Min(60)
    private long sessionLifetimeSeconds = 2_592_000;

    @Min(1)
    private int smsLifetimeSeconds = 300;

    @Min(1)
    private int smsMaxAttempts = 5;

    @Min(1)
    private int smsCooldownSeconds = 60;

    @Min(1)
    private int smsPhoneHourlyLimit = 10;

    @Min(1)
    private int smsSourceHourlyLimit = 20;

    @Min(1)
    private int smsGlobalHourlyLimit = 1000;

    @Min(1)
    private int authAttemptsPerMinute = 20;

    public long getSessionLifetimeSeconds() {
        return sessionLifetimeSeconds;
    }

    public void setSessionLifetimeSeconds(long value) {
        sessionLifetimeSeconds = value;
    }

    public int getSmsLifetimeSeconds() {
        return smsLifetimeSeconds;
    }

    public void setSmsLifetimeSeconds(int value) {
        smsLifetimeSeconds = value;
    }

    public int getSmsMaxAttempts() {
        return smsMaxAttempts;
    }

    public void setSmsMaxAttempts(int value) {
        smsMaxAttempts = value;
    }

    public int getSmsCooldownSeconds() {
        return smsCooldownSeconds;
    }

    public void setSmsCooldownSeconds(int value) {
        smsCooldownSeconds = value;
    }

    public int getSmsPhoneHourlyLimit() {
        return smsPhoneHourlyLimit;
    }

    public void setSmsPhoneHourlyLimit(int value) {
        smsPhoneHourlyLimit = value;
    }

    public int getSmsSourceHourlyLimit() {
        return smsSourceHourlyLimit;
    }

    public void setSmsSourceHourlyLimit(int value) {
        smsSourceHourlyLimit = value;
    }

    public int getSmsGlobalHourlyLimit() {
        return smsGlobalHourlyLimit;
    }

    public void setSmsGlobalHourlyLimit(int value) {
        smsGlobalHourlyLimit = value;
    }

    public int getAuthAttemptsPerMinute() {
        return authAttemptsPerMinute;
    }

    public void setAuthAttemptsPerMinute(int value) {
        authAttemptsPerMinute = value;
    }
}
