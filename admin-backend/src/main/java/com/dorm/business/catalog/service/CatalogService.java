package com.dorm.business.catalog.service;

import static com.dorm.business.catalog.model.CatalogModels.*;

import com.dorm.business.catalog.mapper.CatalogMapper;
import com.dorm.business.catalog.model.CatalogModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.shared.BusinessIds;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final CatalogMapper mapper;

    public CatalogService(CatalogMapper mapper) {
        this.mapper = mapper;
    }

    public List<Category> categories() {
        return mapper.categories().stream()
                .map(c -> new Category(Long.toString(c.id()), c.name(), c.iconUrl()))
                .toList();
    }

    public ProductPage products(String categoryId, String keyword, int page, int pageSize) {
        return products(categoryId, keyword, ProductSort.DEFAULT, page, pageSize);
    }

    public ProductPage products(
            String categoryId, String keyword, ProductSort sortBy, int page, int pageSize) {
        if (page < 1 || pageSize < 1 || pageSize > 50)
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "分页范围不正确");
        if (sortBy == null)
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "商品排序方式不正确");
        Long category = categoryId == null ? null : BusinessIds.parse(categoryId);
        String search = keyword == null ? null : keyword.trim();
        if (search != null && search.length() > 80)
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "搜索词最多80字符");
        if (search != null && search.isEmpty()) search = null;
        var products =
                mapper.products(
                        category,
                        search,
                        sortBy.value(),
                        pageSize,
                        (long) (page - 1) * pageSize);
        var variants =
                products.isEmpty()
                        ? List.<VariantRow>of()
                        : mapper.variantsForProducts(
                                products.stream().map(ProductRow::id).toList());
        Map<Long, VariantRow> first = new HashMap<>();
        variants.stream()
                .sorted(Comparator.comparingLong(VariantRow::id))
                .forEach(v -> first.putIfAbsent(v.productId(), v));
        var summaries =
                products.stream()
                        .map(
                                p -> {
                                    var v = first.get(p.id());
                                    if (v == null)
                                        throw new BusinessException(
                                                BusinessFailure.DEPENDENCY_UNAVAILABLE,
                                                "商品数据已变化，请稍后重试");
                                    return new ProductSummary(
                                            Long.toString(p.id()),
                                            Long.toString(p.categoryId()),
                                            p.name(),
                                            p.coverImageUrl(),
                                            variant(v));
                                })
                        .toList();
        return new ProductPage(summaries, page, pageSize, mapper.count(category, search));
    }

    public ProductDetail detail(long id) {
        var p = mapper.product(id);
        if (p == null) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        var variants =
                mapper.variantsForProducts(List.of(id)).stream()
                        .sorted(Comparator.comparingLong(VariantRow::id))
                        .map(CatalogService::variant)
                        .toList();
        if (variants.isEmpty()) throw BusinessException.of(BusinessFailure.NOT_FOUND);
        return new ProductDetail(
                Long.toString(p.id()),
                Long.toString(p.categoryId()),
                p.name(),
                p.description(),
                p.coverImageUrl(),
                variants.getFirst().id(),
                variants);
    }

    public List<VariantStatus> batch(BatchRequest input) {
        if (input.variantIds() == null
                || input.variantIds().isEmpty()
                || input.variantIds().size() > 100)
            throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        List<Long> ids = input.variantIds().stream().map(BusinessIds::parse).toList();
        if (new HashSet<>(ids).size() != ids.size())
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "规格ID不能重复");
        var found =
                mapper.variants(ids).stream()
                        .collect(Collectors.toMap(VariantRow::id, Function.identity()));
        return ids.stream()
                .map(
                        id -> {
                            var v = found.get(id);
                            if (v == null) return invalid(id, "not_found");
                            if (!visible(v)) return invalid(id, "unavailable");
                            return new VariantStatus(
                                    Long.toString(id),
                                    Long.toString(v.productId()),
                                    v.productName(),
                                    v.name(),
                                    v.coverImageUrl(),
                                    v.priceCents(),
                                    v.groupPriceCents(),
                                    v.availableQuantity(),
                                    availability(v));
                        })
                .toList();
    }

    public List<VariantRow> variants(List<Long> ids) {
        return mapper.variants(ids);
    }

    public static boolean visible(VariantRow v) {
        return v.enabled() && v.categoryEnabled() && "active".equals(v.productStatus());
    }

    private static Variant variant(VariantRow v) {
        return new Variant(
                Long.toString(v.id()),
                v.name(),
                v.priceCents(),
                v.groupPriceCents(),
                v.availableQuantity(),
                availability(v));
    }

    private static String availability(VariantRow v) {
        return v.availableQuantity() > 0 ? "available" : "sold_out";
    }

    private static VariantStatus invalid(long id, String status) {
        return new VariantStatus(Long.toString(id), null, null, null, null, null, null, 0, status);
    }
}
