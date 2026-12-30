package com.dorm.business.catalog.service;

import com.dorm.business.catalog.mapper.CatalogMapper;
import com.dorm.business.catalog.model.AssistantCatalogModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.business.shared.BusinessIds;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true, timeout = 2)
public class AssistantCatalogService {
    private final CatalogMapper mapper;
    public AssistantCatalogService(CatalogMapper mapper) { this.mapper = mapper; }

    public SearchResult search(SearchInput input) {
        String keyword = input.keyword() == null ? null : input.keyword().strip();
        if (keyword != null && keyword.length() > 80) invalid();
        if (keyword != null && keyword.isEmpty()) keyword = null;
        if (input.maxUnitPriceCents() != null && input.maxUnitPriceCents() < 0) invalid();
        List<String> excluded = input.excludedKeywords() == null ? List.of() : input.excludedKeywords();
        if (excluded.size() > 100 || excluded.stream().anyMatch(s -> s == null || s.isBlank() || s.length() > 80)) invalid();
        var ids = input.excludedVariantIds() == null ? List.<Long>of() : ids(input.excludedVariantIds(), true);
        var rows = mapper.assistantSearch(input.categoryId() == null ? null : BusinessIds.parse(input.categoryId()),
                keyword, input.maxUnitPriceCents(), excluded, ids);
        return new SearchResult(rows.stream().limit(24).map(v -> {
            String description = Objects.requireNonNullElse(v.description(), "");
            return new CandidateVariant(Long.toString(v.productId()), Long.toString(v.id()),
                    v.productName(), v.variantName(), excerpt(description), description.length() > 500,
                    v.priceCents(), Math.max(v.availableQuantity(), 0));
        }).toList(), rows.size() > 24);
    }

    public List<VariantFact> facts(List<String> variantIds) {
        var ids = ids(variantIds, false);
        var found = mapper.assistantVariants(ids).stream().collect(Collectors.toMap(VariantRow::id, Function.identity()));
        return ids.stream().map(id -> {
            var v = found.get(id);
            if (v == null) return unavailable(id, "not_found");
            if (!v.enabled() || !v.categoryEnabled() || !"active".equals(v.productStatus())) return unavailable(id, "unavailable");
            return new VariantFact(Long.toString(id), v.availableQuantity() > 0 ? "available" : "sold_out",
                    Long.toString(v.productId()), v.productName(), v.variantName(), Objects.requireNonNullElse(v.description(), ""),
                    Objects.requireNonNullElse(v.coverImageUrl(), ""), v.priceCents(), Math.max(v.availableQuantity(), 0));
        }).toList();
    }

    public static String excerpt(String description) {
        return description == null ? "" : description.substring(0, Math.min(description.length(), 500));
    }
    private static VariantFact unavailable(long id, String status) {
        return new VariantFact(Long.toString(id), status, null, null, null, null, null, null, 0);
    }
    private static List<Long> ids(List<String> ids, boolean emptyAllowed) {
        if (ids == null || (!emptyAllowed && ids.isEmpty()) || ids.size() > 100) invalid();
        var parsed = ids.stream().map(BusinessIds::parse).toList();
        if (new HashSet<>(parsed).size() != parsed.size()) invalid();
        return parsed;
    }
    private static void invalid() { throw BusinessException.of(BusinessFailure.INVALID_INPUT); }
}
