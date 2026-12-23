package com.dorm.business.cart.service;

import com.dorm.business.cart.entity.CartItemEntity;
import com.dorm.business.cart.mapper.CartMapper;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.catalog.model.CatalogModels;
import com.dorm.business.catalog.service.CatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.shared.BusinessIds;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartService {
    private final CartMapper mapper;
    private final CatalogService catalog;

    public CartService(CartMapper mapper, CatalogService catalog) {
        this.mapper = mapper;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public CartModels.Snapshot list(long customerId) {
        var rows = mapper.list(customerId);
        if (rows.isEmpty()) return new CartModels.Snapshot(List.of());
        var statuses = catalog.batch(new CatalogModels.BatchRequest(
                rows.stream().map(row -> Long.toString(row.variantId())).toList()));
        var byId = statuses.stream().collect(Collectors.toMap(CatalogModels.VariantStatus::variantId, Function.identity()));
        return new CartModels.Snapshot(rows.stream().map(row -> {
            var status = byId.get(Long.toString(row.variantId()));
            return new CartModels.Item(status.variantId(), status.productId(), status.productName(),
                    status.variantName(), status.coverImageUrl(), status.priceCents(),
                    status.groupPriceCents(), status.availableQuantity(), status.availability(),
                    row.quantity(), row.selected());
        }).toList());
    }

    @Transactional
    public CartModels.Snapshot add(long customerId, List<CartModels.ItemInput> input) {
        var additions = quantities(input);
        lock(customerId);
        var rows = mapper.list(customerId);
        var existing = rows.stream().collect(Collectors.toMap(CartItemEntity::variantId, Function.identity()));
        long newCount = additions.keySet().stream().filter(id -> !existing.containsKey(id)).count();
        if (rows.size() + newCount > 100)
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "购物袋最多100种规格");
        var targets = new LinkedHashMap<Long, Integer>();
        additions.forEach((id, added) -> {
            int current = existing.containsKey(id) ? existing.get(id).quantity() : 0;
            int target = current + added;
            quantity(target);
            targets.put(id, target);
        });
        available(targets);
        var now = now();
        targets.forEach((id, target) -> {
            if (existing.containsKey(id)) mapper.quantity(customerId, id, target, now);
            else mapper.insert(customerId, id, target, now);
        });
        return list(customerId);
    }

    @Transactional
    public CartModels.Snapshot quantity(long customerId, long variantId, Integer quantity) {
        quantity(quantity);
        lock(customerId);
        if (mapper.list(customerId).stream().noneMatch(row -> row.variantId() == variantId))
            throw BusinessException.of(BusinessFailure.NOT_FOUND);
        available(Map.of(variantId, quantity));
        mapper.quantity(customerId, variantId, quantity, now());
        return list(customerId);
    }

    @Transactional
    public CartModels.Snapshot selection(long customerId, List<String> variantIds, Boolean selected) {
        var ids = ids(variantIds);
        if (selected == null) throw BusinessException.field("selected", "请选择勾选状态");
        lock(customerId);
        var rows = mapper.list(customerId).stream().collect(Collectors.toMap(CartItemEntity::variantId, Function.identity()));
        if (!rows.keySet().containsAll(ids)) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        if (selected) {
            var targets = new LinkedHashMap<Long, Integer>();
            ids.forEach(id -> targets.put(id, rows.get(id).quantity()));
            available(targets);
        }
        mapper.selection(customerId, ids, selected, now());
        return list(customerId);
    }

    @Transactional
    public CartModels.Snapshot delete(long customerId, List<String> variantIds) {
        var ids = ids(variantIds);
        lock(customerId);
        mapper.delete(customerId, ids);
        return list(customerId);
    }

    /** Shopping-bag orders take the same cart lock before locking product variants. */
    @Transactional
    public void lock(long customerId) {
        mapper.ensureCart(customerId, now());
        mapper.lockCart(customerId);
    }

    @Transactional
    public void consume(long customerId, List<CartModels.ItemInput> purchased) {
        var quantities = quantities(purchased);
        lock(customerId);
        var now = now();
        quantities.forEach((id, count) -> {
            mapper.deletePurchased(customerId, id, count);
            mapper.subtractPurchased(customerId, id, count, now);
        });
    }

    private void available(Map<Long, Integer> quantities) {
        for (var status : catalog.batch(new CatalogModels.BatchRequest(
                quantities.keySet().stream().map(String::valueOf).toList()))) {
            if (!"available".equals(status.availability())
                    || quantities.get(BusinessIds.parse(status.variantId())) > status.availableQuantity())
                throw BusinessException.of(BusinessFailure.OUT_OF_STOCK);
        }
    }

    private static LinkedHashMap<Long, Integer> quantities(List<CartModels.ItemInput> input) {
        if (input == null || input.isEmpty() || input.size() > 100)
            throw BusinessException.field("items", "请选择1～100种规格");
        var values = new LinkedHashMap<Long, Integer>();
        for (var item : input) {
            if (item == null) throw BusinessException.field("items", "商品项不能为空");
            long id = BusinessIds.parse(item.variantId());
            quantity(item.quantity());
            if (values.putIfAbsent(id, item.quantity()) != null)
                throw BusinessException.field("items", "规格不能重复");
        }
        return values;
    }

    private static List<Long> ids(List<String> values) {
        if (values == null || values.isEmpty() || values.size() > 100)
            throw BusinessException.field("variantIds", "请选择1～100种规格");
        var ids = values.stream().map(BusinessIds::parse).toList();
        if (new HashSet<>(ids).size() != ids.size())
            throw BusinessException.field("variantIds", "规格不能重复");
        return ids;
    }

    private static void quantity(Integer value) {
        if (value == null || value < 1 || value > 99)
            throw BusinessException.field("quantity", "每种规格数量为1～99件");
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
