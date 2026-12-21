package com.dorm.modules.admin.service.management.finance;

import com.dorm.business.payment.model.PaymentManagementModels;
import com.dorm.business.payment.service.PaymentManagementService;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.refund.model.RefundManagementModels;
import com.dorm.business.refund.service.RefundManagementService;
import com.dorm.business.refund.service.RefundService;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.finance.AdminFinanceDtos;
import com.dorm.modules.admin.service.management.AdminManagementInputs;
import com.dorm.modules.admin.service.management.audit.AdminAuditContext;
import com.dorm.modules.admin.service.management.audit.AdminAuditService;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

/** Channel calls deliberately have no entry transaction; domain callbacks join each durable stage. */
@Service
public class AdminFinanceService {
    private final PaymentManagementService payments;
    private final RefundManagementService refunds;
    private final PaymentService paymentActions;
    private final RefundService refundActions;
    private final AdminAuditService audit;
    private final PermissionChecker permissions;
    public AdminFinanceService(PaymentManagementService payments, RefundManagementService refunds,
                               PaymentService paymentActions, RefundService refundActions, AdminAuditService audit, PermissionChecker permissions) {
        this.payments = payments; this.refunds = refunds; this.paymentActions = paymentActions; this.refundActions = refundActions; this.audit = audit;
        this.permissions = permissions;
    }

    public AdminPage<AdminFinanceDtos.PaymentSummary> payments(String orderId, String merchantPaymentNo, String provider,
            String status, String fundingSource, Instant from, Instant to, int page, int size) {
        AdminManagementInputs.page(page, size); AdminManagementInputs.period(from, to);
        var query = new PaymentManagementModels.Query(AdminManagementInputs.optionalId(orderId, "orderId"),
                AdminManagementInputs.optional(merchantPaymentNo, "merchantPaymentNo", 64),
                AdminManagementInputs.choice(provider, "provider", Set.of("wechat", "alipay")),
                AdminManagementInputs.choice(status, "status", Set.of("created", "processing", "succeeded", "closed")),
                AdminManagementInputs.choice(fundingSource, "fundingSource", Set.of("simulated", "real", "unverified")),
                AdminManagementInputs.utc(from), AdminManagementInputs.utc(to), page, size);
        var found = payments.list(query);
        return AdminPage.of(found.list().stream().map(AdminFinanceService::payment).toList(), page, size, found.total());
    }

    public AdminFinanceDtos.PaymentDetail paymentDetail(AuthenticatedUser actor, String id) {
        var found = payments.detail(AdminManagementInputs.id(id, "id"));
        return new AdminFinanceDtos.PaymentDetail(payment(found.payment()), found.refundRequests().stream()
                .map(r -> new AdminFinanceDtos.RefundBrief(Long.toString(r.id()), r.source(), r.status(), r.amountCents(), timestamp(r.createdAt()))).toList(),
                found.safetyNote(), has(actor, "finance:payment:reconcile") ? found.allowedActions() : java.util.List.of());
    }

    public AdminFinanceDtos.PaymentDetail reconcile(AuthenticatedUser actor, String id) {
        long key = AdminManagementInputs.id(id, "id");
        AdminAuditContext.target("finance.payment.reconcile", "payment", Long.toString(key));
        paymentActions.reconcile(key, stage -> audit.success(actor, "finance.payment.reconcile", "payment", Long.toString(key), stage));
        return paymentDetail(actor, id);
    }

    public AdminPage<AdminFinanceDtos.RefundSummary> refunds(String id, String orderId, String customerId, String source,
            String status, Instant from, Instant to, int page, int size) {
        AdminManagementInputs.page(page, size); AdminManagementInputs.period(from, to);
        var query = new RefundManagementModels.Query(AdminManagementInputs.optionalId(id, "id"),
                AdminManagementInputs.optionalId(orderId, "orderId"), AdminManagementInputs.optionalId(customerId, "customerId"),
                AdminManagementInputs.choice(source, "source", Set.of("customer", "system")),
                AdminManagementInputs.choice(status, "status", Set.of("pending_review", "approved", "processing", "succeeded", "rejected", "failed")),
                AdminManagementInputs.utc(from), AdminManagementInputs.utc(to), page, size);
        var found = refunds.list(query);
        return AdminPage.of(found.list().stream().map(AdminFinanceService::refund).toList(), page, size, found.total());
    }

    public AdminFinanceDtos.RefundDetail refundDetail(AuthenticatedUser actor, String id) {
        var found = refunds.detail(AdminManagementInputs.id(id, "id"));
        var facts = found.order();
        var delivery = facts.deliveryStatus() == null ? null : new AdminFinanceDtos.DeliveryFacts(facts.deliveryStatus(), timestamp(facts.startedAt()), timestamp(facts.deliveredAt()), timestamp(facts.stoppedAt()));
        return new AdminFinanceDtos.RefundDetail(refund(found.request()), payment(payments.payment(found.request().paymentId())), facts.lifecycleStatus(), delivery,
                found.transactions().stream().map(t -> new AdminFinanceDtos.RefundTransaction(Long.toString(t.id()), t.merchantRefundNo(), t.providerRefundNo(), t.provider(), t.initiatedBy(), t.amountCents(), t.status(),
                        safeFailure(t.failureCode()), timestamp(t.createdAt()), timestamp(t.updatedAt()), timestamp(t.succeededAt()))).toList(), found.allowedActions().stream()
                .filter(action -> has(actor, "execute".equals(action) ? "finance:refund:execute" : "finance:refund:review")).toList());
    }

    public AdminFinanceDtos.RefundDetail review(AuthenticatedUser actor, String id, AdminFinanceDtos.Review input) {
        long key = AdminManagementInputs.id(id, "id");
        AdminAuditContext.target("finance.refund.review", "refund_request", Long.toString(key));
        refundActions.review(key, "approve".equals(input.decision()), "admin:" + actor.id(), input.note(), input.stopFulfilment(),
                stage -> audit.success(actor, "finance.refund.review", "refund_request", Long.toString(key), stage));
        return refundDetail(actor, id);
    }

    public AdminFinanceDtos.RefundDetail execute(AuthenticatedUser actor, String id) {
        long key = AdminManagementInputs.id(id, "id");
        AdminAuditContext.target("finance.refund.execute", "refund_request", Long.toString(key));
        refundActions.executeApproved(key, "admin:" + actor.id(),
                stage -> audit.success(actor, "finance.refund.execute", "refund_request", Long.toString(key), stage));
        return refundDetail(actor, id);
    }

    public static AdminFinanceDtos.PaymentSummary payment(PaymentManagementModels.PaymentRow r) {
        return new AdminFinanceDtos.PaymentSummary(Long.toString(r.id()), Long.toString(r.orderId()), Long.toString(r.payerCustomerId()), r.merchantPaymentNo(), r.provider(), r.scene(), r.status(),
                r.requestedAmountCents(), r.receivedAmountCents(), r.accepted(), r.refundedAmountCents(), r.inFlightRefundAmountCents(), r.fundingSource(), r.providerTransactionNo(),
                timestamp(r.expiresAt()), timestamp(r.succeededAt()), timestamp(r.closedAt()), timestamp(r.createdAt()), timestamp(r.updatedAt()));
    }
    private static AdminFinanceDtos.RefundSummary refund(RefundManagementModels.RefundRow r) {
        return new AdminFinanceDtos.RefundSummary(Long.toString(r.id()), Long.toString(r.orderId()), Long.toString(r.paymentId()), Long.toString(r.customerId()),
                r.requestedByCustomerId() == null ? null : Long.toString(r.requestedByCustomerId()), r.source(), r.reason(), r.amountCents(), r.refundedAmountCents(), r.status(), r.reviewNote(), r.handledBy(),
                timestamp(r.reviewedAt()), timestamp(r.createdAt()), timestamp(r.updatedAt()));
    }
    private static String safeFailure(String value) { return value != null && value.matches("[A-Za-z0-9_.-]{1,80}") ? value : null; }
    private boolean has(AuthenticatedUser actor, String permission) {
        try { permissions.requirePermissions(actor, permission); return true; }
        catch (BizException failure) {
            if (failure.error() == BusinessError.PERMISSION_DENIED || failure.error() == BusinessError.ACCOUNT_WITHOUT_ROLE || failure.error() == BusinessError.ACCOUNT_WITHOUT_PERMISSION) return false;
            throw failure;
        }
    }
    private static Instant timestamp(LocalDateTime value) { return value == null ? null : value.toInstant(ZoneOffset.UTC); }
}
