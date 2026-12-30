package com.dorm.business.assistant.service;

import com.dorm.business.assistant.model.AssistantModels.*;
import com.dorm.business.cart.model.CartModels;
import com.dorm.business.cart.service.CartService;
import com.dorm.business.catalog.model.AssistantCatalogModels.VariantFact;
import com.dorm.business.catalog.service.AssistantCatalogService;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.shared.BusinessIds;
import com.dorm.business.shop.service.ShopService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Bounded read-only estimate; does not reserve stock or call order pricing. */
@Service
public class AssistantRecommendationService {
    private final AssistantCatalogService catalog;
    private final ShopService shop;
    private final CartService cart;
    public AssistantRecommendationService(AssistantCatalogService catalog, ShopService shop, CartService cart) {
        this.catalog = catalog; this.shop = shop; this.cart = cart;
    }

    @Transactional(readOnly = true, timeout = 2)
    public BuildResult build(long customerId, BuildInput input) {
        validate(input);
        boolean topUp = input.mode().equals("top_up");
        var settings = shop.settings();
        int fee = settings.deliveryFeeCents();
        Integer threshold = settings.freeDeliveryThresholdCents();
        if (fee < 0 || (threshold != null && threshold < 0)) throw BusinessException.of(BusinessFailure.FEATURE_UNAVAILABLE);
        List<CartModels.Item> base = topUp ? cart.list(customerId).items() : List.of();
        long baseAmount = 0;
        for (var item : base) if (item.selected()) {
            if (!"available".equals(item.availability()) || item.priceCents() == null || item.quantity() > item.availableQuantity())
                return info("购物袋中勾选的商品已不可售或库存不足，请先调整购物袋后再凑单。");
            baseAmount += (long) item.priceCents() * item.quantity();
        }
        if (baseAmount > Integer.MAX_VALUE) return info("购物袋金额超出可核算范围，请先调整购物袋。");
        if (topUp && threshold == null) return info("店铺尚未启用免配送门槛，无需为免配送凑单。");
        if (topUp && baseAmount >= threshold) return info("当前勾选商品已达到免配送门槛，无需继续凑单。");
        if (input.preferredVariants().isEmpty()) return noMatch();
        var existing = base.stream().collect(Collectors.toMap(CartModels.Item::variantId, Function.identity()));
        var preferences = input.preferredVariants().stream().collect(Collectors.toMap(PreferredVariant::variantId, Function.identity()));
        var facts = catalog.facts(input.preferredVariants().stream().map(PreferredVariant::variantId).toList());
        var factsById = facts.stream().collect(Collectors.toMap(VariantFact::variantId, Function.identity()));
        List<Option> options = new ArrayList<>();
        for (int rank = 0; rank < input.preferredVariants().size(); rank++) {
            var p = input.preferredVariants().get(rank);
            var v = factsById.get(p.variantId());
            if (v == null || !"available".equals(v.availability()) || v.priceCents() == null || v.priceCents() < 0) continue;
            var saved = existing.get(v.variantId());
            if (topUp && saved != null && !saved.selected()) continue;
            int current = saved == null ? 0 : saved.quantity();
            int max = Math.min(10, Math.min(99 - current, v.availableQuantity() - current));
            if (input.budgetCents() == null && !topUp) max = Math.min(max, 1);
            if (max > 0) options.add(new Option(v, preferences.get(v.variantId()).reason(), rank, max, saved == null));
        }
        var search = new Search(input, baseAmount, fee, threshold, topUp ? Math.max(0, 100 - base.size()) : 100);
        enumerate(options, 0, new ArrayList<>(), 0, 0, search);
        if (search.best == null) return noMatch();
        var chosen = search.best;
        var items = chosen.lines.stream().map(line -> new Item(line.option.fact.productId(), line.option.fact.variantId(),
                line.option.fact.productName(), line.option.fact.variantName(), line.option.fact.coverImageUrl(), line.quantity,
                line.option.fact.priceCents(), cents((long)line.option.fact.priceCents() * line.quantity),
                line.option.fact.availableQuantity(), line.option.reason)).toList();
        long estimatedItems = baseAmount + chosen.amount;
        int delivery = delivery(estimatedItems, fee, threshold);
        var recommendation = new Recommendation(input.mode(), input.budgetCents(), input.budgetBasis(), items,
                base.stream().map(i -> new BaseCartItem(i.variantId(), i.quantity(), i.selected())).toList(),
                cents(baseAmount), cents(chosen.amount), cents(estimatedItems), delivery, cents(estimatedItems + delivery),
                threshold, threshold == null ? null : cents(Math.max(0L, threshold - estimatedItems)));
        String text = "本次新增商品约" + money(chosen.amount) + "元，商品预计金额" + money(estimatedItems)
                + "元，预计配送费" + money(delivery) + "元，预计合计" + money(estimatedItems + delivery) + "元。"
                + (delivery == 0 ? "按当前店铺规则免配送。" : "") + "价格与库存以加购及结算时为准。";
        return new BuildResult("recommendation", text, recommendation);
    }

    private static void enumerate(List<Option> options, int start, List<Line> lines, long amount, int newKinds, Search search) {
        if (!lines.isEmpty()) search.consider(lines, amount);
        if (lines.size() == 3) return;
        for (int i = start; i < options.size(); i++) {
            var option = options.get(i);
            int kinds = newKinds + (option.newKind ? 1 : 0);
            if (kinds > search.newKindSlots) continue;
            for (int quantity = 1; quantity <= option.max; quantity++) {
                long next = amount + (long) option.fact.priceCents() * quantity;
                if (next > Integer.MAX_VALUE || search.base + next > Integer.MAX_VALUE || search.overBudgetLowerBound(next)) break;
                lines.add(new Line(option, quantity));
                enumerate(options, i + 1, lines, next, kinds, search);
                lines.removeLast();
            }
        }
    }
    private record Option(VariantFact fact, String reason, int rank, int max, boolean newKind) {}
    private record Line(Option option, int quantity) {}
    private record Combination(List<Line> lines, long amount) {}
    private static class Search {
        final BuildInput input; final long base; final int fee; final Integer threshold; final int newKindSlots;
        Combination best;
        Search(BuildInput input, long base, int fee, Integer threshold, int slots) {
            this.input=input; this.base=base; this.fee=fee; this.threshold=threshold; this.newKindSlots=slots;
        }
        boolean overBudgetLowerBound(long amount) {
            if (input.budgetCents() == null) return false;
            long lower = "additional_items".equals(input.budgetBasis()) ? amount : base + amount;
            return lower > input.budgetCents();
        }
        void consider(List<Line> lines, long amount) {
            long goods = base + amount;
            long total = goods + delivery(goods, fee, threshold);
            if (total > Integer.MAX_VALUE || (input.mode().equals("top_up") && goods < threshold)) return;
            long compared = switch (Objects.requireNonNullElse(input.budgetBasis(), "items")) {
                case "additional_items" -> amount;
                case "estimated_total" -> total;
                default -> goods;
            };
            if (input.budgetCents() != null && compared > input.budgetCents()) return;
            var candidate = new Combination(List.copyOf(lines), amount);
            if (best == null || compare(candidate, best) < 0) best = candidate;
        }
        int compare(Combination a, Combination b) {
            int result;
            if (input.mode().equals("top_up")) {
                result = Long.compare(a.amount, b.amount); if (result != 0) return result;
                result = Integer.compare(a.lines.size(), b.lines.size()); if (result != 0) return result;
            } else {
                // Lexicographic candidate preference; a longer prefix does not force extra purchases.
                for (int i=0; i<Math.min(a.lines.size(), b.lines.size()); i++) {
                    result = Integer.compare(a.lines.get(i).option.rank, b.lines.get(i).option.rank);
                    if (result != 0) return result;
                }
            }
            result = Integer.compare(count(a), count(b)); if (result != 0) return result;
            result = Integer.compare(a.lines.size(), b.lines.size()); if (result != 0) return result;
            for (int i=0; i<a.lines.size(); i++) {
                result = Integer.compare(a.lines.get(i).option.rank, b.lines.get(i).option.rank); if (result != 0) return result;
                result = Long.compare(Long.parseLong(a.lines.get(i).option.fact.variantId()), Long.parseLong(b.lines.get(i).option.fact.variantId()));
                if (result != 0) return result;
            }
            return 0;
        }
        int count(Combination c) { return c.lines.stream().mapToInt(Line::quantity).sum(); }
    }
    private static void validate(BuildInput input) {
        if (input == null || !Set.of("recommend", "top_up").contains(Objects.requireNonNullElse(input.mode(), ""))
                || (input.budgetCents() == null) != (input.budgetBasis() == null)
                || (input.budgetCents() != null && (input.budgetCents() < 0 || !Set.of("items", "additional_items", "estimated_total").contains(input.budgetBasis())))
                || input.preferredVariants() == null || input.preferredVariants().size() > 12) invalid();
        Set<Long> ids = new HashSet<>();
        for (var p : input.preferredVariants()) {
            if (p == null || p.reason() == null || p.reason().isBlank() || p.reason().length() > 200 || !ids.add(BusinessIds.parse(p.variantId()))) invalid();
        }
    }
    private static int delivery(long amount, int fee, Integer threshold) { return threshold != null && amount >= threshold ? 0 : fee; }
    private static int cents(long value) { return Math.toIntExact(value); }
    private static String money(long value) { return BigDecimal.valueOf(value, 2).toPlainString(); }
    private static BuildResult info(String text) { return new BuildResult("information", text, null); }
    private static BuildResult noMatch() { return new BuildResult("no_match", "在本次候选范围内未找到满足预算和库存条件的组合，可以调整条件后再试。", null); }
    private static void invalid() { throw BusinessException.of(BusinessFailure.INVALID_INPUT); }
}
