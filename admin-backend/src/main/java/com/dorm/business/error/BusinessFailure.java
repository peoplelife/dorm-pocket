package com.dorm.business.error;

/** Domain failure reasons; transport-specific codes belong to the entry modules. */
public enum BusinessFailure {
    INVALID_INPUT,
    INVALID_VERIFICATION_CODE,
    SESSION_EXPIRED,
    INVALID_CREDENTIALS,
    FORBIDDEN,
    NOT_FOUND,
    PRICE_CHANGED,
    OUT_OF_STOCK,
    GROUP_CHANGED,
    INVALID_ORDER_STATE,
    PAYMENT_UNCONFIRMED,
    REFUND_UNAVAILABLE,
    USERNAME_TAKEN,
    PHONE_TAKEN,
    ACCOUNT_ALREADY_CONFIGURED,
    RATE_LIMITED,
    INTERNAL_ERROR,
    DEPENDENCY_UNAVAILABLE,
    FEATURE_UNAVAILABLE
}
