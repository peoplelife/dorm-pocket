package com.dorm.modules.admin.error;

import com.dorm.business.error.BusinessFailure;

/** Stable management protocol mapping; domain failures contain no transport codes. */
public enum ManagementError {
    INVALID_INPUT(100001, 200),
    FORBIDDEN(110004, 200),
    AUTH_REQUIRED(110005, 200),
    INVALID_CREDENTIALS(110001, 200),
    NOT_FOUND(180001, 200),
    INVALID_STATE(180002, 200),
    CONFLICT(180003, 200),
    PAYMENT_UNCONFIRMED(180004, 200),
    OUT_OF_STOCK(180005, 200),
    REFUND_UNAVAILABLE(180006, 200),
    FEATURE_UNAVAILABLE(180007, 200),
    RATE_LIMITED(100002, 200),
    INTERNAL_ERROR(500000, 500),
    DEPENDENCY_UNAVAILABLE(180101, 503);

    private final int code;
    private final int httpStatus;

    ManagementError(int code, int httpStatus) {
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public int code() { return code; }
    public int httpStatus() { return httpStatus; }

    public static ManagementError from(BusinessFailure reason) {
        return switch (reason) {
            case INVALID_INPUT, INVALID_VERIFICATION_CODE -> INVALID_INPUT;
            case FORBIDDEN -> FORBIDDEN;
            case SESSION_EXPIRED -> AUTH_REQUIRED;
            case INVALID_CREDENTIALS -> INVALID_CREDENTIALS;
            case NOT_FOUND -> NOT_FOUND;
            case CONFLICT, PRICE_CHANGED, GROUP_CHANGED, USERNAME_TAKEN,
                    PHONE_TAKEN, ACCOUNT_ALREADY_CONFIGURED -> CONFLICT;
            case INVALID_ORDER_STATE -> INVALID_STATE;
            case PAYMENT_UNCONFIRMED -> PAYMENT_UNCONFIRMED;
            case OUT_OF_STOCK -> OUT_OF_STOCK;
            case REFUND_UNAVAILABLE -> REFUND_UNAVAILABLE;
            case FEATURE_UNAVAILABLE -> FEATURE_UNAVAILABLE;
            case RATE_LIMITED -> RATE_LIMITED;
            case INTERNAL_ERROR -> INTERNAL_ERROR;
            case DEPENDENCY_UNAVAILABLE -> DEPENDENCY_UNAVAILABLE;
        };
    }
}
