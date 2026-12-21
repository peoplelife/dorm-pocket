package com.dorm.modules.app.security;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.springframework.security.core.context.SecurityContextHolder;

public final class AppIdentity {
    private AppIdentity() {}

    public static long customerId() {
        Long value = optionalCustomerId();
        if (value == null) throw BusinessException.of(BusinessFailure.SESSION_EXPIRED);
        return value;
    }

    public static Long optionalCustomerId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                        && authentication.getPrincipal() instanceof AppPrincipal principal
                ? principal.customerId()
                : null;
    }
}
