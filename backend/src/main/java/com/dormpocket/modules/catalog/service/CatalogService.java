package com.dormpocket.modules.catalog.service;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.common.web.PageResponse;
import com.dormpocket.modules.catalog.dto.CatalogDtos.Category;
import com.dormpocket.modules.catalog.dto.CatalogDtos.ProductDetail;
import com.dormpocket.modules.catalog.dto.CatalogDtos.ProductSummary;
import com.dormpocket.modules.catalog.dto.CatalogDtos.Sku;
import com.dormpocket.modules.catalog.mapper.CatalogMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final CatalogMapper mapper;

    public CatalogService(CatalogMapper mapper) {
        this.mapper = mapper;
    }

    public List<Category> categories() {
        return mapper.categories();
    }

    public PageResponse<ProductSummary> products(Long categoryId, String keyword, int page, int pageSize) {
        String query = keyword == null || keyword.isBlank() ? null : keyword.strip();
        long offset = ((long) page - 1) * pageSize;
        long total = mapper.count(categoryId, query);
        var products = offset < total ? mapper.products(categoryId, query, pageSize, offset).stream()
                .map(row -> new ProductSummary(row.id(), row.categoryId(), row.name(), row.coverImageUrl(),
                        row.fromPriceCents(), row.fromGroupPriceCents(), row.availability(),
                        new Sku(row.defaultSkuId(), row.defaultSpecName(), row.defaultPriceCents(),
                                row.defaultGroupPriceCents(), row.defaultAvailability())))
                .toList() : List.<ProductSummary>of();
        return new PageResponse<>(products, page, pageSize, total);
    }

    public ProductDetail product(long id) {
        var product = mapper.product(id);
        if (product == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "商品不存在");
        }
        return new ProductDetail(product.id(), product.categoryId(), product.name(), product.description(),
                product.coverImageUrl(), mapper.skus(id));
    }
}
