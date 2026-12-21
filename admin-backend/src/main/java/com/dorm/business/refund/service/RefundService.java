package com.dorm.business.refund.service;

import static com.dorm.business.refund.model.RefundModels.*;

import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.order.service.OrderLifecycleService;
import com.dorm.business.payment.entity.PaymentEntity;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.model.PaymentOrderRow;
import com.dorm.business.payment.service.PaymentAccountingService;
import com.dorm.business.payment.service.PaymentRules;
import com.dorm.business.refund.entity.NewRefundRequestEntity;
import com.dorm.business.refund.entity.NewRefundTransactionEntity;
import com.dorm.business.refund.entity.RefundRequestEntity;
import com.dorm.business.refund.entity.RefundTransactionEntity;
import com.dorm.business.refund.mapper.RefundMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@Service
public class RefundService {
    private final RefundMapper mapper;
    private final PaymentAccountingService payments;
    private final PaymentGateway gateway;
    private final DeliveryService delivery;
    private final OrderLifecycleService orders;
    private final TransactionTemplate tx;

    public RefundService(
            RefundMapper mapper,
            PaymentAccountingService payments,
            PaymentGateway gateway,
            DeliveryService delivery,
            OrderLifecycleService orders,
            PlatformTransactionManager transactionManager) {
        this.mapper = mapper;
        this.payments = payments;
        this.gateway = gateway;
        this.delivery = delivery;
        this.orders = orders;
        this.tx = new TransactionTemplate(transactionManager);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public RefundCreated create(long customerId, long orderId, String reason) {
        String cleaned = reason == null ? "" : reason.trim();
        if (cleaned.isEmpty() || cleaned.codePointCount(0, cleaned.length()) > 500)
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        return Objects.requireNonNull(
                tx.execute(
                        ignored -> {
                            PaymentOrderRow order = payments.lockOrderWithGroup(orderId);
                            if (order.payerCustomerId() != customerId)
                                throw BusinessException.of(BusinessFailure.NOT_FOUND);
                            if (order.acceptedPaymentId() == null)
                                throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                            PaymentEntity payment = payments.lockPayment(order.acceptedPaymentId());
                            if (payment == null
                                    || payment.orderId() != orderId
                                    || !"succeeded".equals(payment.status())
                                    || payment.receivedAmountCents() == null)
                                throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                            if (mapper.active(payment.id()) != null)
                                throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                            int remaining =
                                    PaymentRules.remaining(
                                            payment.receivedAmountCents(),
                                            mapper.succeededForPayment(payment.id()),
                                            0);
                            if (remaining == 0)
                                throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                            NewRefundRequestEntity row = new NewRefundRequestEntity();
                            row.orderId = orderId;
                            row.paymentId = payment.id();
                            row.customerId = customerId;
                            row.reason = cleaned;
                            row.amountCents = remaining;
                            row.now = now();
                            mapper.create(row);
                            return new RefundCreated(
                                    Long.toString(row.id),
                                    "pending_review",
                                    remaining,
                                    utc(row.now));
                        }));
    }

    public RefundDetail detail(long customerId, long requestId) {
        return Objects.requireNonNull(
                tx.execute(
                        ignored -> {
                            RefundRequestEntity row = mapper.request(requestId);
                            if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
                            PaymentOrderRow order = payments.order(row.orderId());
                            if (order == null || order.payerCustomerId() != customerId)
                                throw BusinessException.of(BusinessFailure.NOT_FOUND);
                            var transactions =
                                    mapper.transactions(requestId).stream()
                                            .map(
                                                    t ->
                                                            new RefundTransaction(
                                                                    Long.toString(t.id()),
                                                                    t.amountCents(),
                                                                    t.status(),
                                                                    utc(t.createdAt()),
                                                                    utc(t.succeededAt())))
                                            .toList();
                            return new RefundDetail(
                                    Long.toString(row.id()),
                                    Long.toString(row.orderId()),
                                    row.source(),
                                    row.reason(),
                                    row.amountCents(),
                                    Math.toIntExact(mapper.succeededForRequest(row.id())),
                                    row.status(),
                                    statusMessage(row.status()),
                                    row.reviewNote(),
                                    utc(row.createdAt()),
                                    utc(row.reviewedAt()),
                                    transactions);
                        }));
    }

    /** Internal operating action. There is deliberately no public App approval endpoint. */
    public void review(
            long requestId, boolean approve, String handler, String note, boolean stopFulfilment) {
        review(requestId, approve, handler, note, stopFulfilment, ignored -> {});
    }

    public void review(long requestId, boolean approve, String handler, String note,
                       boolean stopFulfilment, Consumer<String> audit) {
        if (handler == null
                || handler.isBlank()
                || handler.length() > 80
                || note != null && note.length() > 500
                || !approve && (note == null || note.isBlank()))
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        RefundRequestEntity reference = mapper.request(requestId);
        if (reference == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        tx.executeWithoutResult(
                ignored -> {
                    PaymentOrderRow order = payments.lockOrderWithGroup(reference.orderId());
                    PaymentEntity payment = payments.lockPayment(reference.paymentId());
                    RefundRequestEntity row = mapper.lockRequest(requestId);
                    if (!Set.of("pending_review", "failed").contains(row.status())) {
                        if (approve && Set.of("approved", "processing", "succeeded").contains(row.status())
                                || !approve && "rejected".equals(row.status())) {
                            audit.accept("stage=review_replay;status=" + row.status());
                            return;
                        }
                        throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                    }
                    if (approve) {
                        Long active = mapper.active(payment.id());
                        if (active != null && active != requestId)
                            throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                        assertBudget(payment, row);
                        String delivery = this.delivery.statusForRefund(order.id());
                        if (Objects.equals(order.acceptedPaymentId(), payment.id())
                                && "processing".equals(order.lifecycleStatus())
                                && !"stopped".equals(delivery)) {
                            if (!stopFulfilment)
                                throw new BusinessException(
                                        BusinessFailure.INVALID_ORDER_STATE, "请先确认中止配送再批准退款");
                            this.delivery.stopForRefund(order.id(), now());
                        }
                    }
                    mapper.review(
                            requestId, approve ? "approved" : "rejected", note, handler, now());
                    audit.accept("stage=review;decision=" + (approve ? "approve" : "reject"));
                });
    }

    /** Starts an approved refund or queries its original merchant number after an unknown outcome. */
    public void executeApproved(long requestId) {
        executeApproved(requestId, "system:refund-reconciliation", ignored -> {});
    }

    public void executeApproved(long requestId, Consumer<String> audit) {
        executeApproved(requestId, "system:refund-reconciliation", audit);
    }

    public void executeApproved(long requestId, String initiatedBy, Consumer<String> audit) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Channel refund must run outside a database transaction");
        if (initiatedBy == null || !initiatedBy.matches("admin:[1-9][0-9]{0,18}|system:refund-reconciliation"))
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        Objects.requireNonNull(audit);
        Prepared prepared = prepare(requestId, initiatedBy, audit);
        if (prepared == null) return;
        PaymentGateway.RefundResult result;
        try {
            result =
                    prepared.created
                            ? gateway.refund(command(prepared))
                            : gateway.queryRefund(command(prepared));
        } catch (RuntimeException failure) {
            tx.executeWithoutResult(
                    ignored -> {
                        payments.lockOrderWithGroup(prepared.request.orderId());
                        payments.lockPayment(prepared.payment.id());
                        var request = mapper.lockRequest(requestId);
                        var transaction = mapper.lockTransaction(prepared.transaction.id());
                        if (Set.of("created", "processing").contains(transaction.status())) {
                            mapper.transactionProcessing(transaction.id(), now());
                            mapper.requestStatus(request.id(), "processing", now());
                        }
                        audit.accept("stage=channel_unknown;transactionId=" + transaction.id());
                    });
            throw failure instanceof BusinessException dorm
                    ? dorm
                    : BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
        applyVerified(prepared, result, audit);
    }

    private Prepared prepare(long requestId, String initiatedBy, Consumer<String> audit) {
        RefundRequestEntity reference = mapper.request(requestId);
        if (reference == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return tx.execute(
                ignored -> {
                    payments.lockOrderWithGroup(reference.orderId());
                    PaymentEntity payment = payments.lockPayment(reference.paymentId());
                    RefundRequestEntity request = mapper.lockRequest(requestId);
                    if ("succeeded".equals(request.status())) {
                        audit.accept("stage=already_succeeded");
                        return null;
                    }
                    if (!Set.of("approved", "processing").contains(request.status()))
                        throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                    int remaining = assertBudget(payment, request);
                    RefundTransactionEntity active = mapper.activeTransaction(requestId);
                    if (active != null) {
                        audit.accept("stage=reuse_original;transactionId=" + active.id());
                        return new Prepared(request, payment, active, false);
                    }
                    if (remaining == 0)
                        throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                    // The merchant number is committed before any channel call; unknown results
                    // reuse this row.
                    NewRefundTransactionEntity row = new NewRefundTransactionEntity();
                    row.refundRequestId = requestId;
                    row.provider = payment.provider();
                    row.initiatedBy = initiatedBy;
                    row.amountCents = remaining;
                    row.merchantRefundNo = "R" + UUID.randomUUID().toString().replace("-", "");
                    row.now = now();
                    mapper.createTransaction(row);
                    mapper.requestStatus(requestId, "processing", row.now);
                    audit.accept("stage=prepared_original;transactionId=" + row.id);
                    return new Prepared(request, payment, mapper.transaction(row.id), true);
                });
    }

    public List<Long> reconcilableRefundIds() {
        return mapper.reconcilable();
    }

    private int assertBudget(PaymentEntity payment, RefundRequestEntity request) {
        if (!"succeeded".equals(payment.status()) || payment.receivedAmountCents() == null)
            throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
        long refunded = mapper.succeededForRequest(request.id());
        long remaining = (long) request.amountCents() - refunded;
        int budget =
                PaymentRules.remaining(
                        payment.receivedAmountCents(),
                        mapper.succeededForPayment(payment.id()),
                        mapper.reservedByOthers(payment.id(), request.id()));
        if (remaining < 0 || remaining > budget)
            throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
        return (int) remaining;
    }

    private void applyVerified(Prepared prepared, PaymentGateway.RefundResult result, Consumer<String> audit) {
        validate(prepared.transaction, result);
        tx.executeWithoutResult(
                ignored -> {
                    PaymentOrderRow order = payments.lockOrderWithGroup(prepared.request.orderId());
                    PaymentEntity payment = payments.lockPayment(prepared.payment.id());
                    RefundRequestEntity request = mapper.lockRequest(prepared.request.id());
                    RefundTransactionEntity transaction =
                            mapper.lockTransaction(prepared.transaction.id());
                    validate(transaction, result);
                    if ("succeeded".equals(transaction.status())) {
                        if ("succeeded".equals(result.status())
                                && !Objects.equals(
                                        transaction.providerRefundNo(), result.providerRefundNo()))
                            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
                        audit.accept("stage=verified_replay;status=succeeded");
                        return;
                    }
                    if ("failed".equals(transaction.status())) { audit.accept("stage=verified_replay;status=failed"); return; }
                    LocalDateTime current = now();
                    if (Set.of("created", "processing").contains(result.status())) {
                        mapper.transactionProcessing(transaction.id(), current);
                        mapper.requestStatus(request.id(), "processing", current);
                        audit.accept("stage=verified;status=processing;transactionId=" + transaction.id());
                        return;
                    }
                    if ("succeeded".equals(result.status())) {
                        Long duplicate =
                                mapper.byProvider(result.provider(), result.providerRefundNo());
                        if (duplicate != null && duplicate != transaction.id())
                            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
                        if (transaction.amountCents() > assertBudget(payment, request))
                            throw BusinessException.of(BusinessFailure.REFUND_UNAVAILABLE);
                    }
                    mapper.finishTransaction(
                            transaction.id(),
                            result.status(),
                            result.providerRefundNo(),
                            result.succeededAt() == null
                                    ? null
                                    : LocalDateTime.ofInstant(result.succeededAt(), ZoneOffset.UTC),
                            safeFailureCode(result.failureCode()),
                            current);
                    if ("failed".equals(result.status())) {
                        mapper.requestStatus(request.id(), "failed", current);
                        audit.accept("stage=verified;status=failed;transactionId=" + transaction.id());
                        return;
                    }
                    long confirmed = mapper.succeededForRequest(request.id());
                    mapper.requestStatus(
                            request.id(),
                            confirmed == request.amountCents() ? "succeeded" : "processing",
                            current);
                    audit.accept("stage=verified;status=" + (confirmed == request.amountCents() ? "succeeded" : "processing")
                            + ";transactionId=" + transaction.id());
                    if (Objects.equals(order.acceptedPaymentId(), payment.id())
                            && mapper.succeededForPayment(payment.id())
                                    == payment.receivedAmountCents()) {
                        String delivery = this.delivery.statusForRefund(order.id());
                        if ("processing".equals(order.lifecycleStatus())
                                && "stopped".equals(delivery))
                            orders.closeAfterRefund(order.id(), current);
                        // Completed delivery remains a historical fact; neither a refund nor a
                        // callback restocks products.
                    }
                });
    }

    private static PaymentGateway.RefundCommand command(Prepared row) {
        return new PaymentGateway.RefundCommand(
                row.transaction.merchantRefundNo(),
                row.payment.merchantPaymentNo(),
                row.payment.provider(),
                row.payment.providerTransactionNo(),
                row.transaction.amountCents());
    }

    private static void validate(
            RefundTransactionEntity transaction, PaymentGateway.RefundResult result) {
        if (result == null
                || !transaction.merchantRefundNo().equals(result.merchantRefundNo())
                || !transaction.provider().equals(result.provider())
                || transaction.amountCents() != result.amountCents()
                || result.status() == null
                || !Set.of("created", "processing", "succeeded", "failed")
                        .contains(result.status()))
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        if ("succeeded".equals(result.status())
                && (result.providerRefundNo() == null
                        || result.providerRefundNo().isBlank()
                        || result.providerRefundNo().length() > 100
                        || result.succeededAt() == null))
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
    }

    private static String safeFailureCode(String value) {
        return value != null && value.matches("[A-Za-z0-9_.-]{1,80}") ? value : null;
    }

    private static String statusMessage(String status) {
        return switch (status) {
            case "pending_review" -> "退款申请待审核";
            case "approved" -> "退款申请已通过，等待渠道处理";
            case "processing" -> "退款处理中";
            case "succeeded" -> "退款已完成";
            case "rejected" -> "退款申请未通过";
            case "failed" -> "退款未完成，请联系客服";
            default -> throw new IllegalStateException("Unknown refund status");
        };
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static Instant utc(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private record Prepared(
            RefundRequestEntity request,
            PaymentEntity payment,
            RefundTransactionEntity transaction,
            boolean created) {}
}
