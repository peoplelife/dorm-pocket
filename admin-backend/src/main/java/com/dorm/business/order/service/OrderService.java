package com.dorm.business.order.service;

import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.service.GroupLifecycleService;
import com.dorm.business.inventory.service.InventoryService;
import com.dorm.business.order.entity.NewOrderEntity;
import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.order.entity.OrderItemEntity;
import com.dorm.business.order.mapper.OrderMapper;
import com.dorm.business.order.model.OrderDeliveryRow;
import com.dorm.business.order.model.OrderModels;
import com.dorm.business.order.model.OrderPaymentRow;
import com.dorm.business.order.model.OrderRefundRow;
import com.dorm.business.order.model.RefundedTotal;
import com.dorm.business.order.model.SelectedItem;
import com.dorm.business.order.model.VariantPricingRow;
import com.dorm.business.payment.gateway.PaymentGateway;
import com.dorm.business.payment.service.PaymentService;
import com.dorm.business.shared.BusinessIds;
import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.service.ShopService;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private final OrderMapper mapper;
    private final ShopService shop;
    private final PaymentGateway gateway;
    private final PaymentService payments;
    private final InventoryService inventory;
    private final GroupLifecycleService groups;
    private final CartService carts;
    private final TransactionTemplate writes;

    public OrderService(
            OrderMapper mapper,
            ShopService shop,
            PaymentGateway gateway,
            PaymentService payments,
            InventoryService inventory,
            GroupLifecycleService groups,
            CartService carts,
            PlatformTransactionManager transactions) {
        this.mapper = mapper;
        this.shop = shop;
        this.gateway = gateway;
        this.payments = payments;
        this.inventory = inventory;
        this.groups = groups;
        this.carts = carts;
        this.writes = new TransactionTemplate(transactions);
        this.writes.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public record Creation(OrderModels.Created data, boolean created) {}

    private static Instant utc(LocalDateTime value) {
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private static String id(Long value) {
        return value == null ? null : value.toString();
    }

    private static String key(String value) {
        if (value == null
                || !value.matches(
                        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))
            throw BusinessException.field("submissionKey", "提交键必须为UUID");
        return UUID.fromString(value).toString();
    }

    @Transactional(readOnly = true)
    public OrderModels.Quote quote(long customer, OrderModels.QuoteRequest request, String client) {
        return build(customer, request, client, false, shop.settings());
    }

    private OrderModels.Quote build(
            long customer,
            OrderModels.QuoteRequest input,
            String client,
            boolean lock,
            ShopSettings config) {
        if (input == null || !("individual".equals(input.mode()) || "group".equals(input.mode())))
            throw BusinessException.field("mode", "购买模式不正确");
        var scenes = gateway.scenes(client);
        if (scenes.isEmpty()) throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
        OrderModels.Address address;
        String groupId = null, version = null;
        List<SelectedItem> selections;
        if ("individual".equals(input.mode())) {
            if (input.groupId() != null
                    || input.addressId() == null
                    || input.items() == null
                    || input.items().isEmpty()
                    || input.items().size() > 100)
                throw BusinessException.field("items", "请选择地址及1～100个规格，个人购买不传groupId");
            var row = mapper.address(BusinessIds.parse(input.addressId()), customer);
            if (row == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
            address =
                    new OrderModels.Address(
                            row.buildingName(),
                            row.room(),
                            row.recipientName(),
                            row.recipientPhone());
            String nickname = mapper.nickname(customer);
            if (nickname == null) throw BusinessException.of(BusinessFailure.SESSION_EXPIRED);
            selections = new ArrayList<>();
            Set<Long> distinct = new HashSet<>();
            for (var item : input.items()) {
                if (item == null
                        || item.quantity() == null
                        || item.quantity() < 1
                        || item.quantity() > 99)
                    throw BusinessException.field("items", "数量必须为1～99");
                long variant = BusinessIds.parse(item.variantId());
                if (!distinct.add(variant)) throw BusinessException.field("items", "规格不能重复");
                selections.add(new SelectedItem(customer, nickname, variant, item.quantity()));
            }
        } else {
            if (input.groupId() == null || input.addressId() != null || input.items() != null)
                throw BusinessException.field("groupId", "拼单购买只传groupId，不传个人地址或清单");
            long group = BusinessIds.parse(input.groupId());
            var row = lock ? mapper.lockGroup(group) : mapper.group(group);
            if (row == null || row.hostCustomerId() != customer)
                throw BusinessException.of(BusinessFailure.NOT_FOUND);
            if (!"open".equals(row.status())
                    || !row.expiresAt().isAfter(now())
                    || mapper.members(group) < row.minMembers()
                    || mapper.groupOrder(group) != null)
                throw BusinessException.of(BusinessFailure.GROUP_CHANGED);
            groupId = Long.toString(group);
            version = Long.toString(row.version());
            address =
                    new OrderModels.Address(
                            row.buildingName(),
                            row.room(),
                            row.recipientName(),
                            row.recipientPhone());
            selections = mapper.selections(group);
            if (selections.isEmpty()) throw BusinessException.field("items", "拼单商品不能为空");
        }
        var ids = selections.stream().map(SelectedItem::variantId).distinct().sorted().toList();
        Map<Long, VariantPricingRow> variants = new HashMap<>();
        if (lock)
            for (long variant : ids) {
                var row = mapper.lockVariant(variant);
                if (row != null) variants.put(variant, row);
            }
        else for (var row : mapper.variants(ids)) variants.put(row.id(), row);
        Map<Long, Integer> quantities = new HashMap<>();
        for (var row : selections) quantities.merge(row.variantId(), row.quantity(), Integer::sum);
        for (var entry : quantities.entrySet()) {
            var row = variants.get(entry.getKey());
            if (row == null
                    || !row.enabled()
                    || !row.categoryEnabled()
                    || !"active".equals(row.productStatus())
                    || row.onHandQuantity() - row.reservedQuantity() < entry.getValue())
                throw BusinessException.of(BusinessFailure.OUT_OF_STOCK);
        }
        List<OrderModels.QuoteItem> lines = new ArrayList<>();
        selections.sort(
                Comparator.comparingLong(SelectedItem::customerId)
                        .thenComparingLong(SelectedItem::variantId));
        for (var selected : selections) {
            var variant = variants.get(selected.variantId());
            int payable =
                    groupId != null && variant.groupPriceCents() != null
                            ? variant.groupPriceCents()
                            : variant.priceCents();
            int original = OrderPricing.cents((long) variant.priceCents() * selected.quantity());
            int paid = OrderPricing.cents((long) payable * selected.quantity());
            lines.add(
                    new OrderModels.QuoteItem(
                            Long.toString(selected.customerId()),
                            selected.nickname(),
                            Long.toString(variant.id()),
                            variant.productName(),
                            variant.variantName(),
                            variant.coverImageUrl(),
                            selected.quantity(),
                            variant.priceCents(),
                            payable,
                            original,
                            original - paid,
                            paid));
        }
        var money =
                OrderPricing.money(
                        lines, config.deliveryFeeCents(), config.freeDeliveryThresholdCents());
        var timestamp = Instant.now();
        return new OrderModels.Quote(
                input.mode(),
                groupId,
                version,
                address,
                List.copyOf(lines),
                money,
                timestamp.plusSeconds(config.etaMinMinutes() * 60L),
                timestamp.plusSeconds(config.etaMaxMinutes() * 60L),
                scenes);
    }

    public Creation create(
            long customer, String submissionKey, OrderModels.CreateRequest input, String client) {
        String submission = key(submissionKey);
        var original = mapper.submission(customer, submission);
        if (original != null) return new Creation(created(original), false);
        try {
            return writes.execute(
                    status -> {
                        var existing = mapper.submission(customer, submission);
                        if (existing != null) return new Creation(created(existing), false);
                        if (input == null) throw BusinessException.field("body", "请提交购买信息");
                        if (Boolean.TRUE.equals(input.clearCart())) {
                            if (!"individual".equals(input.mode()))
                                throw BusinessException.field("clearCart", "拼单订单不能扣减个人购物袋");
                            carts.lock(customer);
                        }
                        String note =
                                input.customerNote() == null ? null : input.customerNote().strip();
                        if (note != null && note.length() > 500)
                            throw BusinessException.field("customerNote", "备注最多500字符");
                        var config = shop.settings();
                        var quote =
                                build(
                                        customer,
                                        new OrderModels.QuoteRequest(
                                                input.mode(),
                                                input.addressId(),
                                                input.items(),
                                                input.groupId()),
                                        client,
                                        true,
                                        config);
                        // READ_COMMITTED: a request that waited for variants/group sees the winning
                        // submission.
                        existing = mapper.submission(customer, submission);
                        if (existing != null) return new Creation(created(existing), false);
                        OrderPricing.confirm(
                                quote.groupVersion(),
                                quote.items(),
                                quote.money(),
                                input.confirmation());
                        var timestamp = now();
                        var deadline = timestamp.plusMinutes(config.paymentTimeoutMinutes());
                        if (quote.groupId() != null) {
                            var group = mapper.group(BusinessIds.parse(quote.groupId()));
                            if (group.expiresAt().isBefore(deadline)) deadline = group.expiresAt();
                        }
                        if (!deadline.isAfter(timestamp))
                            throw BusinessException.of(BusinessFailure.GROUP_CHANGED);
                        var row = new NewOrderEntity();
                        row.orderNo = "Q" + UUID.randomUUID().toString().replace("-", "");
                        row.payerCustomerId = customer;
                        row.groupId =
                                quote.groupId() == null ? null : BusinessIds.parse(quote.groupId());
                        row.submissionKey = submission;
                        row.itemsAmountCents = quote.money().itemsAmountCents();
                        row.discountCents = quote.money().discountCents();
                        row.deliveryFeeCents = quote.money().deliveryFeeCents();
                        row.totalCents = quote.money().totalCents();
                        row.paymentExpiresAt = deadline;
                        row.customerNote = note == null || note.isEmpty() ? null : note;
                        row.buildingName = quote.deliveryAddress().buildingName();
                        row.room = quote.deliveryAddress().room();
                        row.recipientName = quote.deliveryAddress().recipientName();
                        row.recipientPhone = quote.deliveryAddress().recipientPhone();
                        row.etaStart = LocalDateTime.ofInstant(quote.etaStart(), ZoneOffset.UTC);
                        row.etaEnd = LocalDateTime.ofInstant(quote.etaEnd(), ZoneOffset.UTC);
                        row.now = timestamp;
                        row.pricingRulesSnapshot =
                                "{\"deliveryFeeCents\":"
                                        + config.deliveryFeeCents()
                                        + ",\"freeDeliveryThresholdCents\":"
                                        + config.freeDeliveryThresholdCents()
                                        + "}";
                        mapper.insert(row);
                        for (var item : quote.items()) mapper.insertItem(row.id, item, timestamp);
                        inventory.reserve(row.id, "customer:" + customer);
                        if (row.groupId != null) groups.lockForOrder(row.groupId, timestamp);
                        if (Boolean.TRUE.equals(input.clearCart()))
                            carts.consume(customer, quote.items().stream()
                                    .map(item -> new CartModels.ItemInput(item.variantId(), item.quantity()))
                                    .toList());
                        return new Creation(created(mapper.order(row.id)), true);
                    });
        } catch (DuplicateKeyException | BusinessException failure) {
            // The whole losing transaction has rolled back, including stock, before reading the
            // winner.
            var winner = mapper.submission(customer, submission);
            if (winner != null) return new Creation(created(winner), false);
            throw failure;
        }
    }

    private OrderModels.Created created(OrderEntity row) {
        return new OrderModels.Created(
                Long.toString(row.id()),
                row.orderNo(),
                row.lifecycleStatus(),
                row.totalCents(),
                utc(row.paymentExpiresAt()));
    }

    public OrderModels.Submission submission(long customer, String value) {
        var row = mapper.submission(customer, key(value));
        return row == null
                ? new OrderModels.Submission("not_found", null, null, null, null, null)
                : new OrderModels.Submission(
                        "found",
                        Long.toString(row.id()),
                        row.orderNo(),
                        row.lifecycleStatus(),
                        row.totalCents(),
                        utc(row.paymentExpiresAt()));
    }

    private record Facts(
            List<OrderItemEntity> items,
            List<OrderPaymentRow> payments,
            List<OrderRefundRow> refunds,
            OrderDeliveryRow delivery,
            long refunded) {
        long received() {
            return payments.stream()
                    .filter(p -> "succeeded".equals(p.status()))
                    .mapToLong(p -> p.receivedAmountCents() == null ? 0 : p.receivedAmountCents())
                    .sum();
        }

        boolean unresolved() {
            return payments.stream()
                    .anyMatch(p -> Set.of("created", "processing").contains(p.status()));
        }

        String refundStatus() {
            if (refunds.stream().anyMatch(r -> "pending_review".equals(r.status())))
                return "in_review";
            if (refunds.stream()
                    .anyMatch(r -> Set.of("approved", "processing").contains(r.status())))
                return "processing";
            if (refunded > 0) return refunded >= received() ? "refunded" : "partially_refunded";
            return refunds.isEmpty()
                    ? "none"
                    : Set.of("rejected", "failed").contains(refunds.getFirst().status())
                            ? refunds.getFirst().status()
                            : "none";
        }
    }

    private Facts facts(long order) {
        return new Facts(
                mapper.items(order),
                mapper.payments(order),
                mapper.refunds(order),
                mapper.delivery(order),
                mapper.refunded(order));
    }

    private String display(OrderEntity order, Facts f) {
        return switch (f.refundStatus()) {
            case "in_review" -> "refund_review";
            case "processing" -> "refund_processing";
            case "refunded" -> "refunded";
            case "partially_refunded" -> "partially_refunded";
            default ->
                    "processing".equals(order.lifecycleStatus())
                            ? (f.delivery() != null && "delivering".equals(f.delivery().status())
                                    ? "delivering"
                                    : "preparing")
                            : order.lifecycleStatus();
        };
    }

    private List<String> actions(OrderEntity order, Facts f, boolean payer) {
        if (!payer) return List.of("contact_support");
        var list = new ArrayList<String>();
        if ("pending_payment".equals(order.lifecycleStatus()) && f.received() == 0) {
            if (order.paymentExpiresAt().isAfter(now())) list.add("pay");
            list.add("cancel");
        }
        if (order.acceptedPaymentId() != null
                && f.refunds().stream()
                        .noneMatch(
                                r ->
                                        r.paymentId() == order.acceptedPaymentId()
                                                && Set.of(
                                                                "pending_review",
                                                                "approved",
                                                                "processing")
                                                        .contains(r.status()))) {
            boolean remaining =
                    f.payments().stream()
                            .filter(p -> p.id() == order.acceptedPaymentId())
                            .anyMatch(
                                    p ->
                                            p.receivedAmountCents() != null
                                                    && p.receivedAmountCents()
                                                            > p.refundedAmountCents());
            if (remaining) list.add("request_refund");
        }
        list.add("contact_support");
        return List.copyOf(list);
    }

    private void readable(OrderEntity row, long customer) {
        if (row == null
                || row.payerCustomerId() != customer
                        && (row.groupId() == null
                                || mapper.membership(row.groupId(), customer) == 0))
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
    }

    @Transactional(readOnly = true)
    public OrderModels.Detail detail(long customer, long order) {
        var row = mapper.order(order);
        readable(row, customer);
        var f = facts(order);
        boolean payer = row.payerCustomerId() == customer;
        var items =
                f.items().stream()
                        .map(
                                i ->
                                        new OrderModels.OrderItem(
                                                Long.toString(i.id()),
                                                Long.toString(i.selectedByCustomerId()),
                                                i.selectedByNickname(),
                                                Long.toString(i.variantId()),
                                                i.productName(),
                                                i.variantName(),
                                                i.coverImageUrl(),
                                                i.quantity(),
                                                i.unitPriceCents(),
                                                i.payableUnitPriceCents(),
                                                OrderPricing.cents(
                                                        (long) i.unitPriceCents() * i.quantity()),
                                                OrderPricing.cents(
                                                        (long)
                                                                        (i.unitPriceCents()
                                                                                - i
                                                                                        .payableUnitPriceCents())
                                                                * i.quantity()),
                                                OrderPricing.cents(
                                                        (long) i.payableUnitPriceCents()
                                                                * i.quantity())))
                        .toList();
        var d = f.delivery();
        var delivery =
                d == null
                        ? null
                        : new OrderModels.Delivery(
                                payer ? d.courierName() : null,
                                payer ? d.courierPhone() : null,
                                utc(d.startedAt()),
                                utc(d.deliveredAt()),
                                utc(d.stoppedAt()));
        var refunds =
                payer
                        ? f.refunds().stream()
                                .map(
                                        r ->
                                                new OrderModels.RefundSummary(
                                                        Long.toString(r.id()),
                                                        r.source(),
                                                        r.amountCents(),
                                                        r.status(),
                                                        utc(r.createdAt())))
                                .toList()
                        : List.<OrderModels.RefundSummary>of();
        return new OrderModels.Detail(
                Long.toString(row.id()),
                row.orderNo(),
                id(row.groupId()),
                payer,
                row.lifecycleStatus(),
                display(row, f),
                f.received() > 0 ? "paid" : "unpaid",
                d == null ? null : d.status(),
                f.refundStatus(),
                new OrderModels.Address(
                        row.buildingName(),
                        payer ? row.room() : null,
                        payer ? row.recipientName() : null,
                        payer ? row.recipientPhone() : null),
                items,
                new OrderModels.Money(
                        row.itemsAmountCents(),
                        row.discountCents(),
                        row.deliveryFeeCents(),
                        row.totalCents()),
                f.received(),
                f.refunded(),
                payer ? row.customerNote() : null,
                utc(row.etaStart()),
                utc(row.etaEnd()),
                utc(row.paymentExpiresAt()),
                utc(row.createdAt()),
                utc(row.paidAt()),
                utc(row.completedAt()),
                utc(row.closedAt()),
                row.closeReason(),
                delivery,
                refunds,
                payer && !f.payments().isEmpty()
                        ? Long.toString(f.payments().getFirst().id())
                        : null,
                actions(row, f, payer));
    }

    @Transactional(readOnly = true)
    public OrderModels.Page page(long customer, String tab, int page, int size) {
        if (!Set.of("all", "unpaid", "delivering", "completed", "after_sale").contains(tab)
                || page < 1
                || size < 1
                || size > 50) throw BusinessException.field("page", "筛选、页码或每页条数不正确");
        var rows = mapper.page(customer, tab, size, (long) (page - 1) * size);
        long total = mapper.count(customer, tab);
        if (rows.isEmpty()) return new OrderModels.Page(List.of(), page, size, total);
        var ids = rows.stream().map(OrderEntity::id).toList();
        var allItems =
                mapper.pageItems(ids).stream()
                        .collect(Collectors.groupingBy(OrderItemEntity::orderId));
        var allPayments =
                mapper.pagePayments(ids).stream()
                        .collect(Collectors.groupingBy(OrderPaymentRow::orderId));
        var allRefunds =
                mapper.pageRefunds(ids).stream()
                        .collect(Collectors.groupingBy(OrderRefundRow::orderId));
        var deliveries =
                mapper.pageDeliveries(ids).stream()
                        .collect(Collectors.toMap(OrderDeliveryRow::orderId, Function.identity()));
        var refunded =
                mapper.pageRefunded(ids).stream()
                        .collect(Collectors.toMap(RefundedTotal::orderId, RefundedTotal::amount));
        var summaries =
                rows.stream()
                        .map(
                                row -> {
                                    var f =
                                            new Facts(
                                                    allItems.getOrDefault(row.id(), List.of()),
                                                    allPayments.getOrDefault(row.id(), List.of()),
                                                    allRefunds.getOrDefault(row.id(), List.of()),
                                                    deliveries.get(row.id()),
                                                    refunded.getOrDefault(row.id(), 0L));
                                    return new OrderModels.Summary(
                                            Long.toString(row.id()),
                                            row.orderNo(),
                                            id(row.groupId()),
                                            row.payerCustomerId() == customer,
                                            row.lifecycleStatus(),
                                            display(row, f),
                                            f.received() > 0 ? "paid" : "unpaid",
                                            f.delivery() == null ? null : f.delivery().status(),
                                            f.refundStatus(),
                                            f.items().stream()
                                                    .mapToInt(OrderItemEntity::quantity)
                                                    .sum(),
                                            f.items().stream()
                                                    .limit(3)
                                                    .map(
                                                            i ->
                                                                    new OrderModels.ItemPreview(
                                                                            i.productName(),
                                                                            i.variantName(),
                                                                            i.coverImageUrl(),
                                                                            i.quantity()))
                                                    .toList(),
                                            row.totalCents(),
                                            utc(row.createdAt()),
                                            utc(row.paymentExpiresAt()),
                                            actions(row, f, row.payerCustomerId() == customer));
                                })
                        .toList();
        return new OrderModels.Page(summaries, page, size, total);
    }

    public OrderModels.Cancelled cancel(long customer, long id, String reason) {
        var before = mapper.order(id);
        if (before == null || before.payerCustomerId() != customer)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        String actual = reason == null || reason.isBlank() ? "客户取消" : reason.strip();
        if (actual.length() > 240) throw BusinessException.field("reason", "取消原因最多240字");
        payments.ensureClosable(id);
        return close(id, actual, customer, "customer:" + customer, () -> {});
    }

    /** Administrative close without impersonating a customer; callback joins only a real change. */
    public OrderModels.Cancelled managementClose(long id, String reason, String actorRef, Runnable afterChange) {
        if (reason == null || reason.isBlank() || reason.trim().length() > 240)
            throw BusinessException.field("reason", "关闭原因必须为1至240个字符");
        Objects.requireNonNull(afterChange, "A transaction participant is required");
        var current = mapper.order(id);
        if (current == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (!"closed".equals(current.lifecycleStatus())) payments.ensureClosable(id);
        return close(id, reason.trim(), null, actorRef, afterChange);
    }

    private OrderModels.Cancelled close(long id, String reason, Long customer, String actorRef, Runnable afterChange) {
        return writes.execute(
                status -> {
                    var initial = mapper.order(id);
                    if (initial == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
                    if (initial.groupId() != null) mapper.lockGroup(initial.groupId());
                    var row = mapper.lockOrder(id);
                    if (customer != null && row.payerCustomerId() != customer)
                        throw BusinessException.of(BusinessFailure.NOT_FOUND);
                    if ("closed".equals(row.lifecycleStatus()))
                        return new OrderModels.Cancelled(
                                Long.toString(id),
                                "closed",
                                utc(row.closedAt()),
                                row.closeReason());
                    if (!"pending_payment".equals(row.lifecycleStatus())
                            || row.acceptedPaymentId() != null)
                        throw BusinessException.of(BusinessFailure.INVALID_ORDER_STATE);
                    if (mapper.payments(id).stream()
                            .anyMatch(
                                    p ->
                                            Set.of("created", "processing").contains(p.status())
                                                    || "succeeded".equals(p.status())
                                                            && (p.receivedAmountCents() == null
                                                                    || p.refundedAmountCents()
                                                                            < p
                                                                                    .receivedAmountCents())))
                        throw BusinessException.of(BusinessFailure.PAYMENT_UNCONFIRMED);
                    inventory.release(id, actorRef);
                    var timestamp = now().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
                    mapper.close(id, reason, timestamp);
                    if (row.groupId() != null) groups.end(row.groupId(), "cancelled", timestamp);
                    afterChange.run();
                    return new OrderModels.Cancelled(
                            Long.toString(id), "closed", utc(timestamp), reason);
                });
    }

    public void expire() {
        for (long id : mapper.expired(now())) {
            try {
                payments.ensureClosable(id);
                close(id, "支付超时", null, "system:order", () -> {});
            } catch (BusinessException e) {
                if (e.reason() != BusinessFailure.PAYMENT_UNCONFIRMED
                        && e.reason() != BusinessFailure.INVALID_ORDER_STATE) throw e;
            }
        }
    }
}
