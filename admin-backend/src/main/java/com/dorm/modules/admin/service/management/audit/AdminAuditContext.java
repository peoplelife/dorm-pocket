package com.dorm.modules.admin.service.management.audit;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Only entry services bind this after DTO/ID validation; never derives data from request bodies. */
public final class AdminAuditContext {
    public static final String ATTRIBUTE = AdminAuditContext.class.getName() + ".target";

    private AdminAuditContext() {}

    public record Target(String action, String objectType, String objectId) {}

    public static void target(String action, String objectType, String objectId) {
        if (action == null || !action.matches("[A-Za-z0-9_.:-]{1,100}")
                || objectType == null || !objectType.matches("[A-Za-z0-9_.:-]{1,50}")
                || objectId != null && !isSafeObjectId(objectId))
            throw new IllegalArgumentException("Only a validated audit target may be bound");
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)
            attributes.getRequest().setAttribute(ATTRIBUTE, new Target(action, objectType, objectId));
    }

    public static boolean isSafeObjectId(String value) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}")) return false;
        try {
            return Long.parseLong(value) > 0;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }
}
