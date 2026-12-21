package com.dorm.business.payment.service;

import static com.dorm.business.payment.model.PaymentModels.*;

import com.dorm.business.delivery.service.DeliveryService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.service.OrderLifecycleService;
import com.dorm.business.payment.entity.NewPaymentEntity;
import com.dorm.business.payment.entity.PaymentEntity;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.mapper.PaymentMapper;
import com.dorm.business.payment.model.PaymentOrderRow;
import com.dorm.business.refund.service.SystemRefundService;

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
public class PaymentService {
    private final PaymentMapper mapper;
    private final PaymentGateway gateway;
    private final InventoryService inventory;
    private final GroupLifecycleService groups;
    private final OrderLifecycleService orders;
    private final DeliveryService delivery;
    private final SystemRefundService systemRefunds;
    private final TransactionTemplate tx;

    public PaymentService(
            PaymentMapper mapper,
            PaymentGateway gateway,
            InventoryService inventory,
            GroupLifecycleService groups,
            OrderLifecycleService orders,
            DeliveryService delivery,
            SystemRefundService systemRefunds,
            PlatformTransactionManager transactionManager) {
        this.mapper = mapper;
        this.gateway = gateway;
        this.inventory = inventory;
        this.groups = groups;
        this.orders = orders;
        this.delivery = delivery;
        this.systemRefunds = systemRefunds;
        this.tx = new TransactionTemplate(transactionManager);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public PreparedPayment create(long customerId, long orderId, String clientType, String scene) {
        if (!PaymentRules.sceneMatchesClient(scene, clientType))
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        if (!gateway.scenes(clientType).contains(scene))
            throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
        gateway.requireConfigured();
        Prepared prepared =
                Objects.requireNonNull(
                        tx.execute(
                                ignored -> {
                                    PaymentOrderRow order = lockOrder(orderId);
                                    requirePayer(order, customerId);
                                    if (!"pending_payment".equals(order.lifecycleStatus())
                                            || order.acceptedPaymentId() != null
                                            || !order.paymentExpiresAt().isAfter(now()))
                                        throw BusinessException.of(
                                                BusinessFailure.INVALID_ORDER_STATE);
                                    PaymentEntity old = mapper.lockUnresolved(orderId);
                                    if (old != null && !old.scene().equals(scene)
                                            && gateway.canCloseUnresolved(command(old))) {
                                        // 只有渠道明确允许本地关单时才可在切换方式前关闭原支付。
                                        mapper.closed(old.id(), now());
                                        old = null;
                                    }
                                    if (old != null) {
                                        if (!old.scene().equals(scene))
                                            throw BusinessException.of(
                                                    BusinessFailure.PAYMENT_UNCONFIRMED);
                                        return new Prepared(old, false);
                                    }
                                    NewPaymentEntity row = new NewPaymentEntity();
                                    row.orderId = orderId;
                                    row.payerCustomerId = customerId;
                                    row.merchantPaymentNo =
                                            gateway.paymentNumberPrefix()
                                                    + UUID.randomUUID().toString().replace("-", "");
                                    row.scene = scene;
                                    row.provider =
                                            scene.startsWith("wechat_") ? "wechat" : "alipay";
                                    String source = gateway.fundingSource();
                                    row.fundingSource = source == null ? "unverified" : source;
                                    if (!Set.of("simulated", "real", "unverified").contains(row.fundingSource))
                                        throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
                                    row.amountCents = order.totalCents();
                                    row.expiresAt = order.paymentExpiresAt();
                                    row.now = now();
                                    mapper.insert(row);
                                    return new Prepared(mapper.payment(row.id), true);
                                }));
        PaymentGateway.PaymentResult result;
        try {
            result =
                    prepared.created
                            ? gateway.start(command(prepared.payment))
                            : gateway.query(command(prepared.payment));
        } catch (RuntimeException failure) {
            // A timeout is not a failed charge. The same merchant number remains durable and
            // unresolved.
            tx.executeWithoutResult(ignored -> mapper.processing(prepared.payment.id(), now()));
            throw dependencyFailure(failure);
        }
        PaymentEntity updated = applyVerified(prepared.payment.id(), result);
        Launch launch =
                Set.of("created", "processing").contains(updated.status())
                        ? validateLaunch(result.launch(), updated.scene())
                        : null;
        return new PreparedPayment(response(updated, launch), prepared.created);
    }

    /** 由渠道能力决定是否支持密码确认；真实渠道使用SDK或托管页面授权。 */
    public PaymentStatusResponse confirm(long customerId, long paymentId, String password) {
        if (password == null || !password.matches("[0-9]{6}"))
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        if (!gateway.supportsPasswordConfirmation())
            throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
        return Objects.requireNonNull(tx.execute(ignored -> {
            PaymentEntity reference = mapper.payment(paymentId);
            if (reference == null || reference.payerCustomerId() != customerId)
                throw BusinessException.of(BusinessFailure.NOT_FOUND);
            PaymentOrderRow order = lockOrder(reference.orderId());
            requirePayer(order, customerId);
            PaymentEntity payment = mapper.lockPayment(paymentId);
            if ("succeeded".equals(payment.status())) return readStatus(customerId, paymentId);
            if (!Set.of("created", "processing").contains(payment.status())
                    || !"pending_payment".equals(order.lifecycleStatus())
                    || !"reserved".equals(order.inventoryStatus())
                    || order.acceptedPaymentId() != null
                    || !order.paymentExpiresAt().isAfter(now())
                    || !payment.expiresAt().isAfter(now()))
                throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
            applyVerified(paymentId, gateway.confirm(command(payment)));
            return readStatus(customerId, paymentId);
        }));
    }

    public PaymentStatusResponse status(long customerId, long paymentId) {
        PaymentEntity payment = mapper.payment(paymentId);
        if (payment == null || payment.payerCustomerId() != customerId)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        // 页面查单主动核验原支付，不依赖对账任务开关；渠道请求在数据库事务之外。
        if (Set.of("created", "processing").contains(payment.status())) reconcile(paymentId);
        return readStatus(customerId, paymentId);
    }

    /** 事务内确认付款后仅读取记录，避免持有订单/支付锁时再次请求渠道。 */
    private PaymentStatusResponse readStatus(long customerId, long paymentId) {
        return Objects.requireNonNull(
                tx.execute(
                        ignored -> {
                            PaymentEntity payment = mapper.payment(paymentId);
                            if (payment == null || payment.payerCustomerId() != customerId)
                                throw BusinessException.of(BusinessFailure.NOT_FOUND);
                            PaymentOrderRow order = mapper.order(payment.orderId());
                            if (order == null)
                                throw BusinessException.of(BusinessFailure.NOT_FOUND);
                            return new PaymentStatusResponse(
                                    Long.toString(payment.id()),
                                    Long.toString(payment.orderId()),
                                    payment.scene(),
                                    payment.status(),
                                    payment.requestedAmountCents(),
                                    payment.receivedAmountCents(),
                                    utc(payment.succeededAt()),
                                    utc(payment.expiresAt()),
                                    Objects.equals(order.acceptedPaymentId(), payment.id()),
                                    "closed".equals(payment.status())
                                            && "pending_payment".equals(order.lifecycleStatus())
                                            && order.acceptedPaymentId() == null
                                            && order.paymentExpiresAt().isAfter(now())
                                            && mapper.unresolved(order.id()).isEmpty());
                        }));
    }

    /** Server-side reconciliation only; never accepts a client's claimed payment result. */
    public void reconcile(long paymentId) {
        reconcileInternal(paymentId, null);
    }

    /** Manual reconciliation audits each durable stage inside its owning transaction. */
    public void reconcile(long paymentId, Consumer<String> audit) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Channel query must run outside a database transaction");
        reconcileInternal(paymentId, Objects.requireNonNull(audit));
    }

    private void reconcileInternal(long paymentId, Consumer<String> audit) {
        PaymentEntity payment = mapper.payment(paymentId);
        if (payment == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        PaymentGateway.PaymentResult result;
        try {
            result = gateway.query(command(payment));
        } catch (RuntimeException failure) {
            if (audit != null) tx.executeWithoutResult(ignored -> {
                lockOrder(payment.orderId());
                PaymentEntity current = mapper.lockPayment(paymentId);
                if (Set.of("created", "processing").contains(current.status())) mapper.processing(paymentId, now());
                audit.accept("stage=query_unknown;status=" + mapper.payment(paymentId).status());
            });
            throw dependencyFailure(failure);
        }
        applyVerified(paymentId, result, audit);
    }

    public List<Long> reconcilablePaymentIds() {
        return mapper.reconcilable();
    }

    /** Call before taking the cancellation transaction's locks, then recheck under the order lock. */
    public void ensureClosable(long orderId) {
        if (org.springframework.transaction.support.TransactionSynchronizationManager
                .isActualTransactionActive())
            throw new IllegalStateException("Channel close must run outside the order transaction");
        for (PaymentEntity payment : mapper.unresolved(orderId)) {
            PaymentGateway.PaymentResult result;
            try {
                result = gateway.close(command(payment));
            } catch (RuntimeException failure) {
                throw BusinessException.of(BusinessFailure.PAYMENT_UNCONFIRMED);
            }
            PaymentEntity updated = applyVerified(payment.id(), result);
            if (!"closed".equals(updated.status()))
                throw BusinessException.of(BusinessFailure.PAYMENT_UNCONFIRMED);
        }
    }

    private PaymentEntity applyVerified(long paymentId, PaymentGateway.PaymentResult result) {
        return applyVerified(paymentId, result, null);
    }

    private PaymentEntity applyVerified(long paymentId, PaymentGateway.PaymentResult result, Consumer<String> audit) {
        PaymentEntity reference = mapper.payment(paymentId);
        if (reference == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        validateResult(reference, result);
        return Objects.requireNonNull(
                tx.execute(
                        ignored -> {
                            PaymentOrderRow order = lockOrder(reference.orderId());
                            PaymentEntity payment = mapper.lockPayment(paymentId);
                            validateResult(payment, result);
                            if ("succeeded".equals(payment.status())) {
                                if ("succeeded".equals(result.status())
                                        && (!Objects.equals(
                                                        payment.providerTransactionNo(),
                                                        result.providerTransactionNo())
                                                || !Objects.equals(
                                                        payment.receivedAmountCents(),
                                                        result.receivedAmountCents())))
                                    throw BusinessException.of(
                                            BusinessFailure.DEPENDENCY_UNAVAILABLE);
                                if (audit != null) audit.accept("stage=verified_replay;status=succeeded");
                                return payment;
                            }
                            LocalDateTime current = now();
                            switch (result.status()) {
                                case "created" -> {
                                    // 密码渠道明确尚未授权，查询后仍可继续输入；不改写真实渠道的在途状态。
                                    if (gateway.supportsPasswordConfirmation()) mapper.awaitingAuthorization(paymentId, current);
                                }
                                case "processing" ->
                                        mapper.processing(paymentId, current);
                                case "closed" -> mapper.closed(paymentId, current);
                                case "succeeded" -> {
                                    Long existing =
                                            mapper.paymentByProvider(
                                                    result.provider(),
                                                    result.providerTransactionNo());
                                    if (existing != null && existing != paymentId)
                                        throw BusinessException.of(
                                                BusinessFailure.DEPENDENCY_UNAVAILABLE);
                                    mapper.succeeded(
                                            paymentId,
                                            result.receivedAmountCents(),
                                            result.providerTransactionNo(),
                                            LocalDateTime.ofInstant(
                                                    result.succeededAt(), ZoneOffset.UTC),
                                            current);
                                    if (PaymentRules.canAccept(
                                            order.lifecycleStatus(),
                                            order.inventoryStatus(),
                                            order.acceptedPaymentId(),
                                            order.totalCents(),
                                            result.receivedAmountCents(),
                                            result.succeededAt(),
                                            utc(order.paymentExpiresAt()))) {
                                        inventory.commit(order.id());
                                        orders.acceptPayment(
                                                order.id(),
                                                paymentId,
                                                LocalDateTime.ofInstant(
                                                        result.succeededAt(), ZoneOffset.UTC),
                                                current);
                                        delivery.prepare(order.id(), current);
                                        if (order.groupId() != null)
                                            groups.complete(order.groupId(), current);
                                    } else {
                                        systemRefunds.ensureCreated(
                                                order.id(),
                                                paymentId,
                                                result.receivedAmountCents(),
                                                current);
                                    }
                                }
                                default ->
                                        throw BusinessException.of(
                                                BusinessFailure.DEPENDENCY_UNAVAILABLE);
                            }
                            PaymentEntity latest = mapper.payment(paymentId);
                            if (audit != null) audit.accept("stage=verified;status=" + latest.status());
                            return latest;
                        }));
    }

    private PaymentOrderRow lockOrder(long orderId) {
        PaymentOrderRow before = mapper.order(orderId);
        if (before == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (before.groupId() != null && mapper.lockGroup(before.groupId()) == null)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        PaymentOrderRow locked = mapper.lockOrder(orderId);
        if (locked == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return locked;
    }

    private static void requirePayer(PaymentOrderRow order, long customerId) {
        if (order.payerCustomerId() != customerId)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
    }

    private static void validateResult(PaymentEntity payment, PaymentGateway.PaymentResult result) {
        if (result == null
                || !payment.merchantPaymentNo().equals(result.merchantPaymentNo())
                || !payment.provider().equals(result.provider())
                || result.status() == null
                || !Set.of("created", "processing", "succeeded", "closed")
                        .contains(result.status()))
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        if ("succeeded".equals(result.status())
                && (result.receivedAmountCents() == null
                        || result.receivedAmountCents() <= 0
                        || result.succeededAt() == null
                        || result.providerTransactionNo() == null
                        || result.providerTransactionNo().isBlank()
                        || result.providerTransactionNo().length() > 100))
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
    }

    private Launch validateLaunch(Launch launch, String scene) {
        if (launch == null) return null;
        if (gateway.supportsPasswordConfirmation() && "password".equals(launch.type())) return launch;
        boolean valid =
                switch (scene) {
                    case "wechat_app" ->
                            "wechat_app".equals(launch.type())
                                    && present(
                                            launch.appId(),
                                            launch.partnerId(),
                                            launch.prepayId(),
                                            launch.packageValue(),
                                            launch.nonceStr(),
                                            launch.timeStamp(),
                                            launch.sign())
                                    && launch.orderString() == null
                                    && launch.redirectUrl() == null;
                    case "alipay_app" ->
                            "alipay_app".equals(launch.type())
                                    && present(launch.orderString())
                                    && launch.appId() == null
                                    && launch.partnerId() == null
                                    && launch.prepayId() == null
                                    && launch.packageValue() == null
                                    && launch.nonceStr() == null
                                    && launch.timeStamp() == null
                                    && launch.sign() == null
                                    && launch.redirectUrl() == null;
                    default ->
                            "redirect".equals(launch.type())
                                    && present(launch.redirectUrl())
                                    && launch.redirectUrl().startsWith("https://")
                                    && launch.appId() == null
                                    && launch.partnerId() == null
                                    && launch.prepayId() == null
                                    && launch.packageValue() == null
                                    && launch.nonceStr() == null
                                    && launch.timeStamp() == null
                                    && launch.sign() == null
                                    && launch.orderString() == null;
                };
        if (!valid) throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        return launch;
    }

    private static boolean present(String... values) {
        for (String value : values) if (value == null || value.isBlank()) return false;
        return true;
    }

    private static BusinessException dependencyFailure(RuntimeException failure) {
        return failure instanceof BusinessException dorm
                ? dorm
                : BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
    }

    private static PaymentGateway.PaymentCommand command(PaymentEntity row) {
        return new PaymentGateway.PaymentCommand(
                row.merchantPaymentNo(),
                Long.toString(row.orderId()),
                row.scene(),
                row.provider(),
                row.requestedAmountCents(),
                utc(row.expiresAt()));
    }

    private static PaymentResponse response(PaymentEntity row, Launch launch) {
        return new PaymentResponse(
                Long.toString(row.id()),
                Long.toString(row.orderId()),
                row.status(),
                row.scene(),
                row.requestedAmountCents(),
                utc(row.expiresAt()),
                launch);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static Instant utc(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private record Prepared(PaymentEntity payment, boolean created) {}
}
