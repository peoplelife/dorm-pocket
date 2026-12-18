package com.dorm.modules.app.error;

import com.dorm.business.error.BusinessFailure;

/** Stable App protocol mapping; shared business never depends on these numbers. */
public enum AppError {
    INVALID_INPUT(40001, 400),
    INVALID_VERIFICATION_CODE(40002, 400),
    SESSION_EXPIRED(40101, 401),
    INVALID_CREDENTIALS(40102, 401),
    FORBIDDEN(40301, 403),
    NOT_FOUND(40401, 404),
    PRICE_CHANGED(40901, 409),
    OUT_OF_STOCK(40902, 409),
    GROUP_CHANGED(40903, 409),
    INVALID_ORDER_STATE(40905, 409),
    PAYMENT_UNCONFIRMED(40907, 409),
    REFUND_UNAVAILABLE(40908, 409),
    USERNAME_TAKEN(40909, 409),
    PHONE_TAKEN(40910, 409),
    ACCOUNT_ALREADY_CONFIGURED(40911, 409),
    CONFLICT(40912, 409),
    RATE_LIMITED(42901, 429),
    INTERNAL_ERROR(50001, 500),
    DEPENDENCY_UNAVAILABLE(50301, 503),
    FEATURE_UNAVAILABLE(50302, 503);

    private final int code;
    private final int status;

    AppError(int code, int status) {
        this.code = code;
        this.status = status;
    }

    public int code() {
        return code;
    }

    public int status() {
        return status;
    }

    public static AppError from(BusinessFailure reason) {
        return valueOf(reason.name());
    }
}
