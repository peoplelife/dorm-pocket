package com.dormpocket.modules.groupbuy.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.DeliveryAddress;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupBuy;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupInvite;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupItem;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupMember;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.GroupMoney;
import com.dormpocket.modules.groupbuy.dto.GroupDtos.InvitePreview;
import com.dormpocket.modules.groupbuy.mapper.GroupMapper;
import com.dormpocket.modules.groupbuy.mapper.GroupMapper.GroupRow;
import com.dormpocket.modules.groupbuy.mapper.GroupMapper.GroupWrite;
import com.dormpocket.modules.groupbuy.mapper.GroupMapper.ItemRow;
import com.dormpocket.modules.store.dto.StoreDtos.StoreInfo;
import com.dormpocket.modules.store.mapper.StoreMapper;
import com.dormpocket.modules.store.service.StoreService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GroupService {
    private static final String FORMING = "forming";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final GroupMapper mapper;
    private final StoreMapper storeMapper;
    private final StoreService store;
    private final ObjectMapper json;
    private final String shareBase;

    public GroupService(GroupMapper mapper, StoreMapper storeMapper, StoreService store, ObjectMapper json,
                        @Value("${dormpocket.group.share-base:}") String shareBase) {
        this.mapper = mapper;
        this.storeMapper = storeMapper;
        this.store = store;
        this.json = json;
        this.shareBase = shareBase.endsWith("/") ? shareBase : shareBase + "/";
    }

    @Transactional
    public GroupBuy create(long userId, long addressId) {
        var row = mapper.address(userId, addressId);
        if (row == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "收货地址不存在");
        }
        checkLocation(row.serviceLocationId());
        var address = new DeliveryAddress(id(row.serviceLocationId()), row.buildingName(), row.deliveryPoint(),
                row.room(), row.contactName(), row.contactPhone());
        StoreInfo settings = store.info(null);
        if (settings.groupMinMembers() < 2) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "店铺尚未完成拼单规则设置");
        }
        Instant now = Instant.now();
        var write = new GroupWrite(userId, row.serviceLocationId(), newCode(), writeAddress(address),
                settings.groupMinMembers(), settings.groupMaxMembers(), now,
                now.plus(settings.groupDurationMinutes(), ChronoUnit.MINUTES));
        mapper.insert(write);
        mapper.addMember(write.id, userId, now);
        var group = mapper.find(write.id);
        return view(group, userId, now, invite(group));
    }

    @Transactional(readOnly = true)
    public GroupBuy detail(long userId, long groupId) {
        GroupRow group = requireMember(mapper.find(groupId), userId);
        return view(group, userId, Instant.now(), null);
    }

    @Transactional(readOnly = true)
    public GroupInvite invite(long userId, long groupId) {
        return invite(requireMember(mapper.find(groupId), userId));
    }

    @Transactional(readOnly = true)
    public InvitePreview preview(String code) {
        validateCode(code);
        GroupRow group = requireGroup(mapper.findByCode(code));
        Instant now = Instant.now();
        requireForming(group, now);
        var members = members(group);
        var host = members.stream().filter(GroupMember::isHost).findFirst().orElseThrow();
        return new InvitePreview(id(group.id()), group.status(), host.nickname(), members.size(), group.maxMembers(),
                group.expiresAt(), now, readAddress(group).buildingName());
    }

    @Transactional
    public GroupBuy join(long userId, String code) {
        validateCode(code);
        GroupRow group = requireGroup(mapper.lockByCode(code));
        Instant now = Instant.now();
        String membership = mapper.membership(group.id(), userId);
        if ("active".equals(membership)) {
            return view(group, userId, now, null);
        }
        requireForming(group, now);
        checkLocation(group.serviceLocationId());
        if (members(group).size() >= group.maxMembers()) {
            throw conflict("GROUP_FULL", "拼单人数已满");
        }
        if ("left".equals(membership)) {
            mapper.rejoin(group.id(), userId, now);
        } else {
            mapper.addMember(group.id(), userId, now);
        }
        return view(group, userId, now, null);
    }

    @Transactional
    public void leave(long userId, long groupId) {
        GroupRow group = requireGroup(mapper.lock(groupId));
        String membership = mapper.membership(group.id(), userId);
        if ("left".equals(membership)) {
            return;
        }
        if (!"active".equals(membership)) {
            throw notFound();
        }
        if (group.hostUserId() == userId) {
            throw forbidden("发起人不能退出自己的拼单，可操作取消");
        }
        Instant now = Instant.now();
        requireForming(group, now);
        mapper.leave(group.id(), userId, now);
        mapper.clearItems(group.id(), userId);
    }

    @Transactional
    public GroupBuy setItem(long userId, long groupId, long skuId, int quantity) {
        GroupRow group = requireMember(mapper.lock(groupId), userId);
        Instant now = Instant.now();
        requireForming(group, now);
        var sku = mapper.sku(skuId);
        if (sku == null || !sku.sellable()) {
            throw conflict("PRODUCT_UNAVAILABLE", "商品规格已下架或不可购买");
        }
        if (mapper.otherQuantity(group.id(), skuId, userId) + quantity > sku.stock()) {
            throw conflict("OUT_OF_STOCK", "当前拼单选购总量超过可售库存");
        }
        mapper.setItem(group.id(), userId, skuId, quantity, now);
        return view(group, userId, now, null);
    }

    @Transactional
    public void deleteItem(long userId, long groupId, long skuId) {
        GroupRow group = requireMember(mapper.lock(groupId), userId);
        requireForming(group, Instant.now());
        mapper.removeItem(group.id(), userId, skuId);
    }

    @Transactional
    public GroupBuy cancel(long userId, long groupId, String reason) {
        GroupRow group = requireMember(mapper.lock(groupId), userId);
        requireHost(group, userId);
        Instant now = Instant.now();
        requireForming(group, now);
        mapper.cancel(group.id(), userId, reason.strip(), now);
        return view(mapper.find(group.id()), userId, now, null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public CheckoutGroup checkout(long hostId, long groupId, boolean lock) {
        GroupRow group = requireMember(lock ? mapper.lock(groupId) : mapper.find(groupId), hostId);
        requireHost(group, hostId);
        requireForming(group, Instant.now());
        checkLocation(group.serviceLocationId());
        var members = members(group);
        var items = summarize(mapper.items(group.id()), store.info(null)).items();
        if (items.stream().anyMatch(item -> "unavailable".equals(item.availability()))) {
            throw conflict("PRODUCT_UNAVAILABLE", "拼单中存在不可购买的商品");
        }
        if (items.stream().anyMatch(item -> "sold_out".equals(item.availability()))) {
            throw conflict("OUT_OF_STOCK", "拼单中存在库存不足的商品");
        }
        if (!ready(group, members, items)) {
            throw conflict("GROUP_NOT_READY", "拼单需要达到最低人数，且每位成员至少选购一件商品");
        }
        return new CheckoutGroup(group.id(), group.expiresAt(), readAddress(group), members, items);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markLocked(long groupId) {
        if (mapper.markLocked(groupId) != 1) {
            throw conflict("GROUP_LOCKED", "该拼单已关闭或锁定");
        }
    }

    @Scheduled(fixedDelayString = "${dormpocket.group.expiry-scan-ms:30000}")
    public void expireForming() {
        mapper.expireForming();
    }

    private GroupBuy view(GroupRow group, long userId, Instant now, GroupInvite invite) {
        var members = members(group);
        var settings = store.info(null);
        var priced = summarize(mapper.items(group.id()), settings);
        DeliveryAddress address = readAddress(group);
        boolean host = group.hostUserId() == userId;
        String status = expired(group, now) && FORMING.equals(group.status()) ? "failed" : group.status();
        boolean canCheckout = host && FORMING.equals(status) && settings.isOpen()
                && ready(group, members, priced.items()) && priced.money().totalCents() > 0
                && storeMapper.isActiveLocation(group.serviceLocationId());
        return new GroupBuy(id(group.id()), status, id(group.hostUserId()), group.minMembers(), group.maxMembers(),
                members.size(), members, priced.items(), host ? address : address.masked(), group.expiresAt(), now,
                priced.money(), canCheckout, invite);
    }

    private List<GroupMember> members(GroupRow group) {
        return mapper.members(group.id()).stream().map(member -> new GroupMember(id(member.userId()), member.nickname(),
                member.userId() == group.hostUserId(), member.joinedAt())).toList();
    }

    private static boolean ready(GroupRow group, List<GroupMember> members, List<GroupItem> items) {
        if (members.size() < group.minMembers() || items.stream().anyMatch(item -> !"available".equals(item.availability()))) {
            return false;
        }
        var shoppers = items.stream().map(GroupItem::selectedByUserId).collect(Collectors.toSet());
        return members.stream().allMatch(member -> shoppers.contains(member.userId()));
    }

    private static PricedItems summarize(List<ItemRow> rows, StoreInfo settings) {
        Map<Long, Long> quantityBySku = new HashMap<>();
        for (ItemRow row : rows) {
            quantityBySku.merge(row.skuId(), (long) row.quantity(), Long::sum);
        }
        List<GroupItem> items = rows.stream().map(row -> {
            String availability = !row.sellable() ? "unavailable"
                    : quantityBySku.get(row.skuId()) > row.stock() ? "sold_out" : "available";
            return new GroupItem(id(row.id()), id(row.skuId()), id(row.userId()), row.productName(), row.specName(),
                    row.quantity(), row.groupPriceCents(), (long) row.groupPriceCents() * row.quantity(), availability);
        }).toList();
        long itemTotal = rows.stream().mapToLong(row -> (long) row.priceCents() * row.quantity()).sum();
        long discounted = items.stream().mapToLong(GroupItem::lineAmountCents).sum();
        long fee = items.isEmpty() || discounted >= settings.freeDeliveryThresholdCents() ? 0 : settings.deliveryFeeCents();
        return new PricedItems(items, new GroupMoney(itemTotal, itemTotal - discounted, fee, discounted + fee));
    }

    private GroupRow requireMember(GroupRow group, long userId) {
        if (group == null || !"active".equals(mapper.membership(group.id(), userId))) {
            throw notFound();
        }
        return group;
    }

    private static GroupRow requireGroup(GroupRow group) {
        if (group == null) {
            throw notFound();
        }
        return group;
    }

    private static void requireHost(GroupRow group, long userId) {
        if (group.hostUserId() != userId) {
            throw forbidden("仅发起人可以操作该拼单");
        }
    }

    private static void requireForming(GroupRow group, Instant now) {
        if ((FORMING.equals(group.status()) || "failed".equals(group.status())) && expired(group, now)) {
            throw conflict("GROUP_EXPIRED", "该拼单已超过加入和选购截止时间");
        }
        if (!FORMING.equals(group.status())) {
            throw conflict("GROUP_LOCKED", "该拼单已关闭或锁定");
        }
    }

    private static boolean expired(GroupRow group, Instant now) {
        return !now.isBefore(group.expiresAt());
    }

    private void checkLocation(long locationId) {
        if (!storeMapper.isActiveLocation(locationId)) {
            throw conflict("DELIVERY_UNAVAILABLE", "所选地址不在当前配送范围内");
        }
    }

    private GroupInvite invite(GroupRow group) {
        return new GroupInvite(id(group.id()), group.inviteCode(),
                shareBase + "#/pages/group/index?inviteCode=" + group.inviteCode());
    }

    private static String newCode() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void validateCode(String code) {
        if (!code.matches("[A-Za-z0-9_-]{32}")) {
            throw notFound();
        }
    }

    private DeliveryAddress readAddress(GroupRow group) {
        try {
            return json.readValue(group.addressSnapshot(), DeliveryAddress.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Invalid stored delivery snapshot");
        }
    }

    private String writeAddress(DeliveryAddress address) {
        try {
            return json.writeValueAsString(address);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize delivery snapshot");
        }
    }

    private static String id(long value) {
        return Long.toString(value);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "拼单或邀请不存在");
    }

    private static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    private static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    private record PricedItems(List<GroupItem> items, GroupMoney money) {}

    public record CheckoutGroup(long groupId, Instant expiresAt, DeliveryAddress address, List<GroupMember> members,
                                List<GroupItem> items) {}
}
