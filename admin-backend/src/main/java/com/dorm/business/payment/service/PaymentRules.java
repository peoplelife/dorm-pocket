package com.dorm.business.payment.service;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import java.time.Instant;
import java.util.Set;

public final class PaymentRules {
    private PaymentRules() {}

    public static boolean sceneMatchesClient(String scene, String clientType) {
        if (scene == null) return false;
        return switch (clientType == null ? "" : clientType) {
            case "h5" -> Set.of("wechat_h5", "alipay_wap").contains(scene);
            case "ios", "android" -> Set.of("wechat_app", "alipay_app").contains(scene);
            default -> false;
        };
    }

    public static int remaining(int received, long succeeded, long reserved) {
        long remaining = (long) received - succeeded - reserved;
        if (received <= 0
                || succeeded < 0
                || reserved < 0
                || remaining < 0
                || remaining > Integer.MAX_VALUE)
            throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
        return (int) remaining;
    }

    public static boolean canAccept(
            String lifecycle,
            String inventory,
            Long acceptedPaymentId,
            int requested,
            int received,
            Instant succeededAt,
            Instant expiresAt) {
        return "pending_payment".equals(lifecycle)
                && "reserved".equals(inventory)
                && acceptedPaymentId == null
                && requested == received
                && succeededAt != null
                && !succeededAt.isAfter(expiresAt);
    }
}
