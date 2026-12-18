package com.dorm.modules.admin.service.management;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.dorm.business.payment.model.PaymentManagementModels;
import com.dorm.business.payment.service.PaymentManagementService;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.refund.model.RefundManagementModels;
import com.dorm.business.refund.service.RefundManagementService;
import com.dorm.business.refund.service.RefundService;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import com.dorm.modules.admin.service.management.finance.AdminFinanceService;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

class FinanceAccessTest {
    @Test
    void allowedActionsFollowLivePermissionsRatherThanCachedRolesOrDomainStatusAlone() {
        var payments = mock(PaymentManagementService.class);
        var refunds = mock(RefundManagementService.class);
        var grants = new HashSet<String>();
        PermissionChecker checker = (actor, needed) -> {
            for (String permission : needed) if (!grants.contains(permission)) throw new BizException(BusinessError.PERMISSION_DENIED);
        };
        var service = new AdminFinanceService(payments, refunds, mock(PaymentService.class), mock(RefundService.class), mock(AdminAuditService.class), checker);
        var actor = new AuthenticatedUser(7, "reader", List.of("super_admin"));
        var now = LocalDateTime.of(2026, 12, 14, 0, 0);
        var payment = new PaymentManagementModels.PaymentRow(1, 2, 3, "P_FIXTURE", "wechat", "wechat_h5", "processing", 500, null, false,
                0, 0, "unverified", null, now.plusMinutes(10), null, null, now, now);
        when(payments.detail(1)).thenReturn(new PaymentManagementModels.Detail(payment, List.of(), "来源待核实", List.of("reconcile")));
        when(payments.payment(1)).thenReturn(payment);
        var request = new RefundManagementModels.RefundRow(4, 2, 1, 3, 3L, "customer", "商品异常", 500, 0, "pending_review", null, null, null, now, now);
        when(refunds.detail(4)).thenReturn(new RefundManagementModels.Detail(request,
                new RefundManagementModels.OrderFacts("processing", "preparing", null, null, null), List.of(), List.of("approve", "reject")));
        assertThat(service.paymentDetail(actor, "1").allowedActions()).isEmpty();
        assertThat(service.refundDetail(actor, "4").allowedActions()).isEmpty();
        grants.add("finance:payment:reconcile"); grants.add("finance:refund:review");
        assertThat(service.paymentDetail(actor, "1").allowedActions()).containsExactly("reconcile");
        assertThat(service.refundDetail(actor, "4").allowedActions()).containsExactly("approve", "reject");
        grants.clear();
        assertThat(service.paymentDetail(actor, "1").allowedActions()).isEmpty();
        assertThat(service.refundDetail(actor, "4").allowedActions()).isEmpty();
    }
}
