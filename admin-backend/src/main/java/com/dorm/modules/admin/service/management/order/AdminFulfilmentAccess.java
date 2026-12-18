package com.dorm.modules.admin.service.management.order;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.business.order.model.OrderManagementModels.Facts;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Capabilities come from the live permission checker, never the JWT's cached role names. */
@Service
public class AdminFulfilmentAccess {
    private final PermissionChecker permissions;

    public AdminFulfilmentAccess(PermissionChecker permissions) { this.permissions = permissions; }

    public boolean has(AuthenticatedUser actor, String permission) {
        try {
            permissions.requirePermissions(actor, permission);
            return true;
        } catch (BizException failure) {
            if (failure.error() == BusinessError.PERMISSION_DENIED
                    || failure.error() == BusinessError.ACCOUNT_WITHOUT_ROLE
                    || failure.error() == BusinessError.ACCOUNT_WITHOUT_PERMISSION) return false;
            throw failure;
        }
    }

    public Capabilities capabilities(AuthenticatedUser actor) {
        return new Capabilities(has(actor, "orders:privacy:read"), has(actor, "finance:payment:read"),
                has(actor, "finance:refund:read"), has(actor, "orders:close"),
                has(actor, "delivery:start"), has(actor, "delivery:complete"));
    }

    public record Capabilities(boolean privacy, boolean payments, boolean refunds, boolean close, boolean start, boolean complete) {
        public boolean contactVisible(Facts facts) {
            return privacy || "processing".equals(facts.order().lifecycleStatus()) && facts.delivery() != null
                    && ("preparing".equals(facts.delivery().status()) || "delivering".equals(facts.delivery().status()));
        }

        public List<String> actions(Facts facts) {
            var actions = new ArrayList<String>();
            var order = facts.order();
            boolean unrefundedReceipt = facts.payments().stream().anyMatch(p -> "succeeded".equals(p.status())
                    && (p.receivedAmountCents() == null || p.refundedAmountCents() < p.receivedAmountCents()));
            if (close && "pending_payment".equals(order.lifecycleStatus()) && order.acceptedPaymentId() == null && !unrefundedReceipt)
                actions.add("close");
            if ("processing".equals(order.lifecycleStatus()) && facts.delivery() != null) {
                if (start && "preparing".equals(facts.delivery().status())) actions.add("start_delivery");
                if (complete && "delivering".equals(facts.delivery().status())) actions.add("complete_delivery");
            }
            return List.copyOf(actions);
        }
    }
}
