package com.dorm.business.catalog.service;

import com.dorm.business.catalog.mapper.CatalogManagementMapper;
import com.dorm.business.catalog.model.CatalogManagementModels.*;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.LongStream;

@Service
@Transactional(readOnly = true)
public class CatalogManagementService {
    private final CatalogManagementMapper mapper;

    public CatalogManagementService(CatalogManagementMapper mapper) { this.mapper = mapper; }

    public Page<CategoryRow> categories(String name, Boolean enabled, int page, int pageSize) {
        pagination(page, pageSize);
        name = search(name);
        return new Page<>(mapper.categories(name, enabled, pageSize, (long) (page - 1) * pageSize),
                page, pageSize, mapper.countCategories(name, enabled));
    }

    public Page<ProductRow> products(String name, Long categoryId, String status, int page, int pageSize) {
        pagination(page, pageSize);
        name = search(name);
        if (categoryId != null && categoryId < 1) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
        if (status != null && !Set.of("draft", "active", "inactive").contains(status))
            throw BusinessException.field("status", "商品状态只能为draft、active或inactive");
        return new Page<>(mapper.products(name, categoryId, status, pageSize, (long) (page - 1) * pageSize),
                page, pageSize, mapper.countProducts(name, categoryId, status));
    }

    public ProductDetail detail(long id) {
        return detail(required(mapper.product(id)), mapper.variants(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CategoryRow createCategory(CategoryCreate input) {
        validateCategory(input.name(), input.iconUrl(), input.sortOrder());
        mapper.insertCategory(input, now());
        return required(mapper.category(mapper.insertedId()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CategoryRow updateCategory(long id, CategoryUpdate input) {
        validateCategory(input.name(), input.iconUrl(), input.sortOrder());
        var before = required(mapper.lockCategory(id));
        expected(input.expectedUpdatedAt(), before.updatedAt());
        // Orders lock these same rows before validating current category/product visibility.
        mapper.lockCategoryVariants(id);
        mapper.updateCategory(id, input, next(before.updatedAt()));
        return required(mapper.category(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProductDetail createProduct(ProductCreate input) {
        validateProduct(input.categoryId(), input.name(), input.coverImageUrl(), input.description(), input.sortOrder());
        required(mapper.lockCategory(input.categoryId()));
        var variants = input.variants() == null ? List.<VariantCreate>of() : input.variants();
        if (variants.size() > 50) throw BusinessException.field("variants", "初始规格最多50项");
        variants.forEach(CatalogManagementService::validateVariant);
        var timestamp = now();
        mapper.insertProduct(input, timestamp);
        long id = mapper.insertedId();
        for (var variant : variants) mapper.insertVariant(id, variant, timestamp);
        return detail(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProductDetail updateProduct(long id, ProductUpdate input) {
        validateProduct(input.categoryId(), input.name(), input.coverImageUrl(), input.description(), input.sortOrder());
        var locked = lockProduct(id, input.categoryId());
        expected(input.expectedUpdatedAt(), locked.product().updatedAt());
        var variants = mapper.lockVariants(id);
        if ("active".equals(locked.product().status()))
            publication(locked.category().enabled(), input.coverImageUrl(), variants);
        mapper.updateProduct(id, input, next(locked.product().updatedAt()));
        return detail(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ProductDetail setProductStatus(long id, String status, Instant expectedUpdatedAt) {
        if (!Set.of("active", "inactive").contains(Objects.toString(status, "")))
            throw BusinessException.field("status", "只能设置上架active或下架inactive");
        var locked = lockProduct(id, null);
        expected(expectedUpdatedAt, locked.product().updatedAt());
        var variants = mapper.lockVariants(id);
        if ("active".equals(status)) publication(locked.category().enabled(), locked.product().coverImageUrl(), variants);
        if (!status.equals(locked.product().status()))
            mapper.setProductStatus(id, status, next(locked.product().updatedAt()));
        return detail(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VariantRow createVariant(long productId, VariantCreate input) {
        validateVariant(input);
        lockProduct(productId, null);
        mapper.lockVariants(productId);
        mapper.insertVariant(productId, input, now());
        return required(mapper.variant(mapper.insertedId()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VariantRow updateVariant(long id, VariantUpdate input) {
        validateVariant(new VariantCreate(input.name(), input.priceCents(), input.groupPriceCents(), true));
        var snapshot = required(mapper.variant(id));
        lockProduct(snapshot.productId(), null);
        var before = mapper.lockVariants(snapshot.productId()).stream().filter(v -> v.id() == id).findFirst()
                .orElseThrow(() -> BusinessException.of(BusinessFailure.NOT_FOUND));
        expected(input.expectedUpdatedAt(), before.updatedAt());
        mapper.updateVariant(id, input, next(before.updatedAt()));
        return required(mapper.variant(id));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VariantRow setVariantEnabled(long id, boolean enabled, Instant expectedUpdatedAt) {
        var snapshot = required(mapper.variant(id));
        lockProduct(snapshot.productId(), null);
        var before = mapper.lockVariants(snapshot.productId()).stream().filter(v -> v.id() == id).findFirst()
                .orElseThrow(() -> BusinessException.of(BusinessFailure.NOT_FOUND));
        expected(expectedUpdatedAt, before.updatedAt());
        if (enabled != before.enabled()) mapper.setVariantEnabled(id, enabled, next(before.updatedAt()));
        return required(mapper.variant(id));
    }

    private LockedProduct lockProduct(long id, Long targetCategoryId) {
        var snapshot = required(mapper.product(id));
        long target = targetCategoryId == null ? snapshot.categoryId() : targetCategoryId;
        CategoryRow category = null;
        for (long categoryId : LongStream.of(snapshot.categoryId(), target).distinct().sorted().toArray()) {
            var row = required(mapper.lockCategory(categoryId));
            if (categoryId == target) category = row;
        }
        var product = required(mapper.lockProduct(id));
        if (product.categoryId() != snapshot.categoryId()) conflict();
        return new LockedProduct(product, category);
    }

    private static ProductDetail detail(ProductRow row, List<VariantRow> variants) {
        String defaultId = variants.stream().filter(VariantRow::enabled).min(Comparator.comparingLong(VariantRow::id))
                .map(v -> Long.toString(v.id())).orElse(null);
        return new ProductDetail(row, defaultId, variants,
                "active".equals(row.status()) ? List.of("update", "deactivate", "createVariant")
                        : List.of("update", "activate", "createVariant"));
    }

    private static void publication(boolean enabled, String image, List<VariantRow> variants) {
        if (!enabled) throw new BusinessException(BusinessFailure.INVALID_INPUT, "请先启用商品分类");
        if (image == null || image.isBlank())
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "上架前请上传有效商品主图");
        image(image, "coverImageUrl");
        var active = variants.stream().filter(VariantRow::enabled).toList();
        if (active.isEmpty()) throw new BusinessException(BusinessFailure.INVALID_INPUT, "上架前至少启用一个规格");
        active.forEach(v -> price(v.priceCents(), v.groupPriceCents()));
    }

    private static void validateCategory(String name, String icon, int order) {
        text(name, "name", 64); image(icon, "iconUrl"); sort(order);
    }

    private static void validateProduct(long category, String name, String image, String description, int order) {
        if (category < 1) throw BusinessException.field("categoryId", "分类ID必须为正整数");
        text(name, "name", 160); image(image, "coverImageUrl"); sort(order);
        if (description != null && description.length() > 20000)
            throw BusinessException.field("description", "描述最多20000字符");
    }

    private static void validateVariant(VariantCreate input) {
        if (input == null) throw BusinessException.field("variants", "规格不能为空");
        text(input.name(), "name", 120); price(input.priceCents(), input.groupPriceCents());
    }

    private static void price(int price, Integer group) {
        if (price < 1) throw BusinessException.field("priceCents", "单买价必须为正整数分");
        if (group != null && (group < 1 || group > price))
            throw BusinessException.field("groupPriceCents", "拼单价必须大于0且不高于单买价");
    }

    private static void image(String value, String field) {
        if (value == null) return;
        if (value.isBlank() || value.length() > 2048 || value.contains("\\"))
            throw BusinessException.field(field, "图片URL不合法");
        try {
            var uri = URI.create(value);
            String decodedPath = uri.getPath();
            boolean local = (value.startsWith("/public/") || value.startsWith("/static/"))
                    && uri.getQuery() == null && uri.getFragment() == null
                    && decodedPath != null && !decodedPath.contains("\\") && !decodedPath.contains("%")
                    && !decodedPath.contains("//")
                    && java.util.Arrays.stream(decodedPath.split("/")).noneMatch(segment -> segment.equals(".") || segment.equals(".."))
                    && decodedPath.equals(uri.normalize().getPath())
                    && decodedPath.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpe?g|gif|webp)$");
            boolean remote = ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null;
            if (!local && !remote) throw new IllegalArgumentException();
        } catch (IllegalArgumentException exception) {
            throw BusinessException.field(field, "图片须为公开图片路径或HTTP(S) URL");
        }
    }

    private static void text(String value, String field, int max) {
        if (value == null || value.isBlank() || value.length() > max)
            throw BusinessException.field(field, "名称不能为空且最多" + max + "字符");
    }

    private static void sort(int value) {
        if (value < 0) throw BusinessException.field("sortOrder", "排序须为非负整数");
    }

    private static String search(String value) {
        if (value == null || value.isBlank()) return null;
        if (value.length() > 160) throw BusinessException.field("name", "搜索词最多160字符");
        return value.trim();
    }

    private static void pagination(int page, int size) {
        if (page < 1 || size < 1 || size > 50) throw BusinessException.of(BusinessFailure.INVALID_INPUT);
    }

    private static void expected(Instant expected, Instant actual) {
        if (expected == null) throw BusinessException.field("expectedUpdatedAt", "请提供读取时的更新时间");
        if (!expected.equals(actual)) conflict();
    }

    private static void conflict() { throw new BusinessException(BusinessFailure.CONFLICT, "资料已变化，请刷新核对后重新保存"); }
    private static Instant now() { return Instant.now().truncatedTo(ChronoUnit.MICROS); }
    private static Instant next(Instant previous) { var now = now(); return now.isAfter(previous) ? now : previous.plusNanos(1000); }
    private static <T> T required(T value) { if (value == null) throw BusinessException.of(BusinessFailure.NOT_FOUND); return value; }
    private record LockedProduct(ProductRow product, CategoryRow category) {}
}
