package com.dorm.business.group.service;

import static com.dorm.business.group.model.GroupModels.*;

import com.dorm.business.address.service.AddressService;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.group.entity.ShoppingGroup;
import com.dorm.business.group.entity.ShoppingGroupMember;
import com.dorm.business.group.mapper.GroupMapper;
import com.dorm.business.group.model.GroupModels.*;
import com.dorm.business.shop.service.ShopService;
import com.dorm.business.shop.entity.ShopSettings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GroupService {
    private final GroupMapper mapper;
    private final AddressService addresses;
    private final ShopService shop;
    private final CatalogService catalog;
    private final GroupInvitationRateLimiter previews;
    private final String publicUrl;
    private final SecureRandom random = new SecureRandom();

    public GroupService(
            GroupMapper mapper,
            AddressService addresses,
            ShopService shop,
            CatalogService catalog,
            GroupInvitationRateLimiter previews,
            @Value("${dorm.app.public-url:}") String publicUrl) {
        this.mapper = mapper;
        this.addresses = addresses;
        this.shop = shop;
        this.catalog = catalog;
        this.previews = previews;
        this.publicUrl = publicUrl;
    }

    @Transactional
    public Created create(long customerId, long addressId) {
        var address = addresses.owned(customerId, addressId);
        var s = shop.settings();
        var now = now();
        if (s.groupMinMembers() < 2
                || s.groupMaxMembers() < s.groupMinMembers()
                || s.groupMaxMembers() > 20
                || s.groupDurationMinutes() < 1)
            throw new BusinessException(BusinessFailure.FEATURE_UNAVAILABLE, "拼单规则尚未配置完整");
        byte[] code = new byte[16];
        random.nextBytes(code);
        mapper.insert(
                new ShoppingGroup(
                        0,
                        customerId,
                        HexFormat.of().formatHex(code),
                        "open",
                        1,
                        s.groupMinMembers(),
                        s.groupMaxMembers(),
                        now.plusMinutes(s.groupDurationMinutes()),
                        address.buildingName(),
                        address.room(),
                        address.recipientName(),
                        address.recipientPhone(),
                        now,
                        now));
        long id = mapper.insertedId();
        mapper.addMember(id, customerId, now);
        return new Created(
                Long.toString(id),
                "1",
                now.plusMinutes(s.groupDurationMinutes()).toInstant(ZoneOffset.UTC));
    }

    @Transactional(readOnly = true)
    public Page page(long customerId, String scope, int page, int size) {
        if (!Set.of("current", "history").contains(scope))
            throw BusinessException.field("scope", "请选择当前拼单或历史拼单");
        if (page < 1 || size < 1 || size > 50)
            throw BusinessException.field("page", "页码从1开始，每页1～50条");
        var now = now();
        long total = mapper.countMine(customerId, scope, now);
        var groups = mapper.pageMine(customerId, scope, now, size, (long) (page - 1) * size);
        if (groups.isEmpty()) return new Page(List.of(), page, size, total);
        var ids = groups.stream().map(ShoppingGroup::id).toList();
        var overviews = mapper.pageOverviews(ids).stream()
                .collect(Collectors.toMap(Overview::groupId, value -> value));
        var allItems = mapper.pageItems(ids).stream().collect(Collectors.groupingBy(ItemView::groupId));
        var settings = groups.stream().anyMatch(group -> "open".equals(effectiveStatus(group, now)))
                && !allItems.isEmpty() ? shop.settings() : null;
        var items = groups.stream().map(group -> {
            var overview = overviews.get(group.id());
            var rows = allItems.getOrDefault(group.id(), List.of());
            var status = effectiveStatus(group, now);
            boolean host = group.hostCustomerId() == customerId;
            return new Summary(Long.toString(group.id()), status, host, overview.hostNickname(),
                    group.buildingName(), host ? group.room() : null,
                    group.minMembers(), group.maxMembers(), overview.memberCount(),
                    group.expiresAt().toInstant(ZoneOffset.UTC), group.createdAt().toInstant(ZoneOffset.UTC),
                    overview.orderId() == null ? null : Long.toString(overview.orderId()),
                    rows.stream().mapToInt(ItemView::quantity).sum(),
                    rows.stream().map(ItemView::coverImageUrl).filter(url -> url != null && !url.isBlank())
                            .distinct().limit(2).toList(),
                    "open".equals(status) ? estimate(rows, settings) : null);
        }).toList();
        return new Page(items, page, size, total);
    }

    @Transactional(readOnly = true)
    public Detail detail(long customerId, long groupId, String clientType) {
        var group = required(mapper.get(groupId));
        requireMember(groupId, customerId);
        String status = effectiveStatus(group, now());
        boolean host = group.hostCustomerId() == customerId;
        var members = mapper.members(groupId);
        var rows = mapper.items(groupId);
        var items =
                rows.stream()
                        .map(
                                v ->
                                        new Item(
                                                Long.toString(v.memberId()),
                                                Long.toString(v.customerId()),
                                                v.nickname(),
                                                Long.toString(v.variantId()),
                                                v.productName(),
                                                v.variantName(),
                                                v.coverImageUrl(),
                                                v.quantity(),
                                                visible(v) ? v.priceCents() : null,
                                                visible(v) ? payable(v) : null,
                                                visible(v) ? v.availableQuantity() : 0,
                                                !visible(v)
                                                        ? "unavailable"
                                                        : v.availableQuantity() > 0
                                                                ? "available"
                                                                : "sold_out"))
                        .toList();
        Money money = "open".equals(status) ? estimate(rows) : null;
        Long orderId = mapper.orderId(groupId);
        var actions = new ArrayList<String>();
        if ("open".equals(status)) {
            actions.add("invite");
            actions.add("edit_own_items");
            actions.add(host ? "cancel" : "leave");
            if (host
                    && members.size() >= group.minMembers()
                    && money != null
                    && shop.shop(clientType).canOrder()) actions.add("checkout");
        }
        if (orderId != null) actions.add("view_order");
        String invitation = "open".equals(status) ? group.invitationCode() : null;
        String url =
                invitation == null || publicUrl.isBlank()
                        ? null
                        : publicUrl.replaceAll("/$", "")
                                + "/#/pages/group/index?invitationCode="
                                + invitation;
        return new Detail(
                Long.toString(group.id()),
                status,
                Long.toString(group.version()),
                Long.toString(group.hostCustomerId()),
                host,
                group.minMembers(),
                group.maxMembers(),
                members.size(),
                group.expiresAt().toInstant(ZoneOffset.UTC),
                invitation,
                url,
                orderId == null ? null : Long.toString(orderId),
                new Address(
                        group.buildingName(),
                        host ? group.room() : null,
                        host ? group.recipientName() : null,
                        host ? group.recipientPhone() : null),
                members.stream()
                        .map(
                                m ->
                                        new Member(
                                                Long.toString(m.customerId()),
                                                m.nickname(),
                                                m.customerId() == group.hostCustomerId(),
                                                m.joinedAt().toInstant(ZoneOffset.UTC)))
                        .toList(),
                items,
                money,
                List.copyOf(actions));
    }

    @Transactional(readOnly = true)
    public Invitation invitation(String code, String source) {
        if (!previews.tryAcquire("dorm-group-preview:" + source))
            throw new BusinessException(BusinessFailure.RATE_LIMITED, "查看邀请过于频繁，请稍后重试");
        var group = required(mapper.byCode(code(code)));
        String status = effectiveStatus(group, now());
        int count = mapper.memberCount(group.id());
        return new Invitation(
                mapper.nickname(group.hostCustomerId()),
                group.buildingName(),
                count,
                group.maxMembers(),
                status,
                group.expiresAt().toInstant(ZoneOffset.UTC),
                "open".equals(status) && count < group.maxMembers());
    }

    @Transactional
    public Joined join(long customerId, String invitationCode) {
        // 首次读取即锁团，避免先建立旧快照后等待锁而漏看刚加入的成员。
        var group = required(mapper.lockByCode(code(invitationCode)));
        var old = mapper.membership(group.id(), customerId);
        if (old != null && old.leftAt() == null)
            return new Joined(
                    Long.toString(group.id()),
                    Long.toString(group.version()),
                    old.joinedAt().toInstant(ZoneOffset.UTC));
        requireOpen(group);
        if (mapper.memberCount(group.id()) >= group.maxMembers())
            throw new BusinessException(BusinessFailure.GROUP_CHANGED, "拼单人数已满");
        var now = now();
        if (old == null) mapper.addMember(group.id(), customerId, now);
        else mapper.rejoin(old.id(), now);
        mapper.bump(group.id(), now);
        return new Joined(
                Long.toString(group.id()),
                Long.toString(group.version() + 1),
                now.toInstant(ZoneOffset.UTC));
    }

    @Transactional
    public Changed quantity(long customerId, long groupId, long variantId, int quantity) {
        if (quantity < 0 || quantity > 99)
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        var group = required(mapper.lock(groupId));
        var member = requireMember(groupId, customerId);
        requireOpen(group);
        Integer previous = mapper.quantity(member.id(), variantId);
        int old = previous == null ? 0 : previous;
        if (old == quantity)
            return new Changed(
                    Long.toString(groupId),
                    Long.toString(group.version()),
                    Long.toString(variantId),
                    quantity);
        if (quantity > old) {
            var variants = catalog.variants(List.of(variantId));
            if (variants.isEmpty()
                    || !CatalogService.visible(variants.getFirst())
                    || variants.getFirst().availableQuantity() < quantity)
                throw new BusinessException(BusinessFailure.OUT_OF_STOCK, "该商品规格暂不可选购或库存不足");
            if (previous == null && mapper.itemCount(groupId) >= 100)
                throw new BusinessException(BusinessFailure.GROUP_CHANGED, "拼单商品条数已达上限");
        }
        var now = now();
        if (quantity == 0) mapper.removeItem(member.id(), variantId);
        else if (previous == null) mapper.addItem(groupId, member.id(), variantId, quantity, now);
        else mapper.changeItem(member.id(), variantId, quantity, now);
        mapper.bump(groupId, now);
        return new Changed(
                Long.toString(groupId),
                Long.toString(group.version() + 1),
                Long.toString(variantId),
                quantity);
    }

    @Transactional
    public void leave(long customerId, long groupId) {
        var group = required(mapper.lock(groupId));
        if (group.hostCustomerId() == customerId)
            throw new BusinessException(BusinessFailure.FORBIDDEN, "发起人请使用取消拼单");
        var member = mapper.membership(groupId, customerId);
        if (member == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (member.leftAt() != null) return;
        requireOpen(group);
        var now = now();
        mapper.clearItems(member.id());
        mapper.leave(member.id(), now);
        mapper.bump(groupId, now);
    }

    @Transactional
    public Cancelled cancel(long customerId, long groupId) {
        var group = required(mapper.lock(groupId));
        if (group.hostCustomerId() != customerId)
            throw BusinessException.of(BusinessFailure.FORBIDDEN);
        if ("cancelled".equals(group.status()))
            return new Cancelled(
                    Long.toString(groupId), "cancelled", Long.toString(group.version()));
        requireOpen(group);
        if (mapper.orderId(groupId) != null)
            throw new BusinessException(BusinessFailure.GROUP_CHANGED, "拼单已生成订单，请在订单中处理");
        mapper.cancel(groupId, now());
        return new Cancelled(
                Long.toString(groupId), "cancelled", Long.toString(group.version() + 1));
    }

    public static String effectiveStatus(ShoppingGroup group, LocalDateTime now) {
        return ("open".equals(group.status()) || "locked".equals(group.status()))
                        && !now.isBefore(group.expiresAt())
                ? "expired"
                : group.status();
    }

    private void requireOpen(ShoppingGroup group) {
        if (!"open".equals(effectiveStatus(group, now())))
            throw new BusinessException(BusinessFailure.GROUP_CHANGED, "拼单已锁定或结束");
    }

    private ShoppingGroupMember requireMember(long groupId, long customerId) {
        var member = mapper.membership(groupId, customerId);
        if (member == null || member.leftAt() != null)
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return member;
    }

    private static ShoppingGroup required(ShoppingGroup group) {
        if (group == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return group;
    }

    private static String code(String value) {
        if (value == null || !value.matches("[0-9a-f]{32}"))
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return value;
    }

    private static boolean visible(ItemView v) {
        return v.variantEnabled() && v.categoryEnabled() && "active".equals(v.productStatus());
    }

    private static int payable(ItemView v) {
        return v.groupPriceCents() == null ? v.priceCents() : v.groupPriceCents();
    }

    private Money estimate(List<ItemView> rows) {
        return rows.isEmpty() ? null : estimate(rows, shop.settings());
    }

    private Money estimate(List<ItemView> rows, ShopSettings settings) {
        if (rows.isEmpty()) return null;
        var quantityByVariant = new HashMap<Long, Integer>();
        for (var row : rows) quantityByVariant.merge(row.variantId(), row.quantity(), Integer::sum);
        long amount = 0, payable = 0;
        for (var row : rows) {
            if (!visible(row) || row.availableQuantity() < quantityByVariant.get(row.variantId()))
                return null;
            amount += (long) row.priceCents() * row.quantity();
            payable += (long) payable(row) * row.quantity();
        }
        int delivery =
                settings.freeDeliveryThresholdCents() != null && payable >= settings.freeDeliveryThresholdCents()
                        ? 0
                        : settings.deliveryFeeCents();
        long total = payable + delivery;
        if (amount > Integer.MAX_VALUE || total > Integer.MAX_VALUE || total <= 0)
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "拼单金额超出支持范围");
        return new Money((int) amount, (int) (amount - payable), delivery, (int) total);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
