package com.dormpocket.modules.catalog.controller;

import com.dormpocket.common.web.ApiResponse;
import com.dormpocket.common.web.Ids;
import com.dormpocket.common.web.PageResponse;
import com.dormpocket.modules.catalog.dto.CatalogDtos.Category;
import com.dormpocket.modules.catalog.dto.CatalogDtos.ProductDetail;
import com.dormpocket.modules.catalog.dto.CatalogDtos.ProductSummary;
import com.dormpocket.modules.catalog.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "商品目录")
public class CatalogController {
    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/categories")
    @Operation(summary = "查询可见分类")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.ok(catalog.categories());
    }

    @GetMapping("/products")
    @Operation(summary = "分页查询上架商品")
    public ApiResponse<PageResponse<ProductSummary>> products(
            @Parameter(name = "page", description = "页码，从 1 开始", example = "1")
            @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(name = "pageSize", description = "每页商品数，1 至 100", example = "20")
            @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(100) int pageSize,
            @Parameter(name = "categoryId", description = "商品分类的十进制字符串 ID", example = "10")
            @RequestParam(name = "categoryId", required = false) String categoryId,
            @Parameter(name = "keyword", description = "商品名或规格名关键字，最多 50 个字符", example = "海盐")
            @RequestParam(name = "keyword", required = false) @Size(max = 50) String keyword
    ) {
        return ApiResponse.ok(catalog.products(categoryId == null ? null : Ids.parse(categoryId), keyword, page, pageSize));
    }

    @GetMapping("/products/{productId}")
    @Operation(summary = "查询单件上架商品及其规格")
    public ApiResponse<ProductDetail> product(
            @Parameter(name = "productId", description = "商品的十进制字符串 ID", example = "101")
            @PathVariable("productId") String productId
    ) {
        return ApiResponse.ok(catalog.product(Ids.parse(productId)));
    }
}
