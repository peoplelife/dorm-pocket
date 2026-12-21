package com.dorm.modules.app.controller.catalog;

import com.dorm.business.shared.BusinessIds;
import com.dorm.common.response.Result;
import com.dorm.modules.app.dto.catalog.AppCatalogDtos;
import com.dorm.modules.app.service.catalog.AppCatalogService;
import com.dorm.modules.app.web.AppWeb;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/app")
@Tag(name = "App分类商品")
public class AppCatalogController {
    private final AppCatalogService service;

    public AppCatalogController(AppCatalogService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    @Operation(summary = "CT01 启用分类及图标")
    public Result<List<AppCatalogDtos.Category>> categories(HttpServletRequest request) {
        return Result.ok(service.categories(), AppWeb.trace(request));
    }

    @GetMapping("/products")
    @Operation(summary = "CT02 按分类及商品名或启用规格名分页查询")
    public Result<AppCatalogDtos.ProductPage> products(
            @RequestParam(name = "categoryId", required = false) String categoryId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @Parameter(
                            description = "排序方式",
                            schema =
                                    @Schema(
                                            type = "string",
                                            defaultValue = "default",
                                            allowableValues = {
                                                "default", "sales", "group_price"
                                            }))
                    @RequestParam(name = "sortBy", defaultValue = "default")
                    AppCatalogDtos.SortBy sortBy,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "pageSize", defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        return Result.ok(
                service.products(categoryId, keyword, sortBy, page, pageSize),
                AppWeb.trace(request));
    }

    @GetMapping("/products/{productId}")
    @Operation(summary = "CT03 商品详情及全部启用规格")
    public Result<AppCatalogDtos.ProductDetail> detail(
            @PathVariable("productId") String productId, HttpServletRequest request) {
        return Result.ok(service.detail(BusinessIds.parse(productId)), AppWeb.trace(request));
    }

    @PostMapping("/variants/batch-query")
    @Operation(summary = "CT04 按输入顺序批量刷新规格可售状态")
    public Result<List<AppCatalogDtos.VariantStatus>> batch(
            @Valid @RequestBody AppCatalogDtos.BatchRequest input, HttpServletRequest request) {
        return Result.ok(service.batch(input), AppWeb.trace(request));
    }
}
