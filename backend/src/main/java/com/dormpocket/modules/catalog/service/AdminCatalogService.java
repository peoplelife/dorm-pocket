package com.dormpocket.modules.catalog.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.common.web.Ids;
import com.dormpocket.common.web.PageResponse;
import com.dormpocket.modules.catalog.dto.AdminCatalogDtos.*;
import com.dormpocket.modules.catalog.mapper.AdminCatalogMapper;
import com.dormpocket.modules.catalog.mapper.AdminCatalogMapper.CategoryWrite;
import com.dormpocket.modules.catalog.mapper.AdminCatalogMapper.ProductWrite;
import com.dormpocket.modules.catalog.mapper.AdminCatalogMapper.SkuWrite;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminCatalogService {
    private final AdminCatalogMapper mapper;
    private final Set<String> imageHosts;

    public AdminCatalogService(AdminCatalogMapper mapper, @Value("${dormpocket.catalog.image-hosts:}") String imageHosts) {
        this.mapper = mapper;
        this.imageHosts = Arrays.stream(imageHosts.split(",")).map(String::strip).filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminProduct> products(Long categoryId, String status, String keyword, int page, int pageSize) {
        String query = keyword == null || keyword.isBlank() ? null : keyword.strip();
        long total = mapper.count(categoryId, status, query);
        long offset = ((long) page - 1) * pageSize;
        return new PageResponse<>(offset < total ? mapper.products(categoryId, status, query, pageSize, offset) : List.of(),
                page, pageSize, total);
    }

    @Transactional(readOnly = true)
    public AdminProductDetail detail(long id) {
        var p = require(mapper.product(id));
        return new AdminProductDetail(p.id(), p.categoryId(), p.name(), p.description(), p.coverImageUrl(),
                p.status(), p.sortOrder(), p.createdAt(), p.updatedAt(), mapper.skus(id));
    }

    @Transactional
    public AdminProduct create(ProductInput input) {
        long categoryId = Ids.parse(input.categoryId());
        require(mapper.category(categoryId));
        mapper.insertProduct(new ProductWrite(0, categoryId, input.name().strip(), input.description(),
                image(input.coverImageUrl()), "draft", input.sortOrder()));
        return require(mapper.product(mapper.insertedId()));
    }

    @Transactional
    public AdminProduct update(long id, ProductPatch patch) {
        var p = require(mapper.lockProduct(id));
        long categoryId = patch.categoryId == null ? Ids.parse(p.categoryId()) : Ids.parse(patch.categoryId);
        var category = require(mapper.category(categoryId));
        String name = text(patch.name, p.name());
        String image = patch.coverWasSupplied() ? image(patch.getCoverImageUrl()) : p.coverImageUrl();
        String state = Objects.requireNonNullElse(patch.status, p.status());
        if ("active".equals(state) && (image == null || !category.isActive() || mapper.activeSkuCount(id) == 0)) {
            throw invalid("上架前必须启用分类、配置主图和至少一个启用规格");
        }
        mapper.updateProduct(new ProductWrite(id, categoryId, name,
                patch.descriptionWasSupplied() ? patch.getDescription() : p.description(), image, state,
                Objects.requireNonNullElse(patch.sortOrder, p.sortOrder())));
        return mapper.product(id);
    }

    @Transactional
    public AdminSku createSku(long productId, SkuInput input) {
        require(mapper.lockProduct(productId));
        price(input.priceCents(), input.groupPriceCents());
        try {
            mapper.insertSku(new SkuWrite(0, productId, input.skuCode().strip(), input.specName().strip(),
                    input.priceCents(), input.groupPriceCents(), input.status()));
        } catch (DuplicateKeyException error) {
            throw new ApiException(HttpStatus.CONFLICT, "RESOURCE_CONFLICT", "规格编码已存在");
        }
        return require(mapper.sku(mapper.insertedId()));
    }

    @Transactional
    public AdminSku updateSku(long id, SkuPatch patch) {
        var product = require(mapper.lockProductBySku(id));
        long productId = Ids.parse(product.id());
        var sku = require(mapper.lockSku(id));
        int price = Objects.requireNonNullElse(patch.priceCents, sku.priceCents());
        Integer groupPrice = patch.groupPriceWasSupplied() ? patch.getGroupPriceCents() : sku.groupPriceCents();
        price(price, groupPrice);
        String state = Objects.requireNonNullElse(patch.status, sku.status());
        if ("active".equals(product.status()) && "active".equals(sku.status()) && "inactive".equals(state)
                && mapper.activeSkuCount(productId) == 1) {
            throw invalid("请先下架商品，再停用最后一个启用规格");
        }
        mapper.updateSku(new SkuWrite(id, productId, sku.skuCode(), text(patch.specName, sku.specName()), price, groupPrice, state));
        return mapper.sku(id);
    }

    public List<AdminCategory> categories() { return mapper.categories(); }

    @Transactional
    public AdminCategory createCategory(CategoryInput input) {
        mapper.insertCategory(new CategoryWrite(0, input.name().strip(), image(input.iconUrl()), input.sortOrder(), input.isActive()));
        return mapper.category(mapper.insertedId());
    }

    @Transactional
    public AdminCategory updateCategory(long id, CategoryPatch patch) {
        var category = require(mapper.lockCategory(id));
        mapper.updateCategory(new CategoryWrite(id, text(patch.name, category.name()),
                patch.iconWasSupplied() ? image(patch.getIconUrl()) : category.iconUrl(),
                Objects.requireNonNullElse(patch.sortOrder, category.sortOrder()),
                Objects.requireNonNullElse(patch.isActive, category.isActive())));
        return mapper.category(id);
    }

    private String image(String value) {
        if (value == null) return null;
        try {
            URI uri = URI.create(value);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getFragment() != null || (uri.getPort() != -1 && uri.getPort() != 443)
                    || !imageHosts.contains(uri.getHost().toLowerCase(Locale.ROOT))) throw invalid("图片必须使用已配置域名的 HTTPS 地址");
            return value;
        } catch (IllegalArgumentException error) {
            throw invalid("图片 URL 格式不正确");
        }
    }

    private static void price(int price, Integer groupPrice) {
        if (price < 0 || (groupPrice != null && (groupPrice < 0 || groupPrice > price))) throw invalid("拼单价不能高于单买价，金额不能为负数");
    }
    private static String text(String incoming, String current) {
        if (incoming == null) return current;
        if (incoming.isBlank()) throw invalid("名称不能为空白");
        return incoming.strip();
    }
    private static <T> T require(T value) {
        if (value == null) throw new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "资源不存在");
        return value;
    }
    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
