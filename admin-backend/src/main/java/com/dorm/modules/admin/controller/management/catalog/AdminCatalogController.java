package com.dorm.modules.admin.controller.management.catalog;

import com.dorm.common.response.Result;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.Permission;
import com.dorm.common.web.TraceIdFilter;
import com.dorm.modules.admin.dto.management.AdminPage;
import com.dorm.modules.admin.dto.management.catalog.AdminCatalogDtos.*;
import com.dorm.modules.admin.service.management.catalog.AdminCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/v1/admin")
@Tag(name = "经营商品目录", description = "分类、商品与规格；资料保存和库存调整分开")
public class AdminCatalogController {
    private final AdminCatalogService catalog;

    public AdminCatalogController(AdminCatalogService catalog) { this.catalog = catalog; }

    @GetMapping("/categories")
    @Permission("catalog:category:read")
    @Operation(summary = "C01 分类经营列表", description = "分页包含启用及停用分类，按排序和ID升序；每页1～50项。")
    public Result<AdminPage<Category>> categories(
            @Parameter(description = "分类名称包含匹配，可省略，最多160字符") @RequestParam(name = "name", required = false) @Size(max = 160) String name,
            @Parameter(description = "启用状态，可省略；true或false") @RequestParam(name = "enabled", required = false) Boolean enabled,
            @Parameter(description = "页码，从1开始，默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50项，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int pageSize,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.categories(name, enabled, page, pageSize), traceId);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Permission("catalog:category:create")
    @Operation(summary = "C02 新增分类", description = "新增分类及成功审计同事务提交；名称不作为去重键。")
    public Result<Category> createCategory(
            @Valid @RequestBody CategoryCreate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.createCategory(actor, input), traceId);
    }

    @PatchMapping("/categories/{id}")
    @Permission("catalog:category:update")
    @Operation(summary = "C03 修改分类资料和启停", description = "完整替换可编辑字段；比较expectedUpdatedAt，停用保留历史引用。")
    public Result<Category> updateCategory(
            @Parameter(description = "分类ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody CategoryUpdate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.updateCategory(actor, id, input), traceId);
    }

    @GetMapping("/products")
    @Permission("catalog:product:read")
    @Operation(summary = "P01 商品经营列表", description = "分页包含草稿、上架和下架商品，按排序和ID升序。")
    public Result<AdminPage<ProductSummary>> products(
            @Parameter(description = "商品名称包含匹配，可省略，最多160字符") @RequestParam(name = "name", required = false) @Size(max = 160) String name,
            @Parameter(description = "分类ID，十进制正整数字符串，可省略") @RequestParam(name = "categoryId", required = false) @Pattern(regexp = "[1-9][0-9]{0,18}") String categoryId,
            @Parameter(description = "商品状态，可省略：draft、active、inactive") @RequestParam(name = "status", required = false) @Pattern(regexp = "draft|active|inactive") String status,
            @Parameter(description = "页码，默认1") @RequestParam(name = "page", defaultValue = "1") @Min(1) int page,
            @Parameter(description = "每页1～50项，默认20") @RequestParam(name = "pageSize", defaultValue = "20") @Min(1) @Max(50) int pageSize,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.products(name, categoryId, status, page, pageSize), traceId);
    }

    @GetMapping("/products/{id}")
    @Permission("catalog:product:read")
    @Operation(summary = "P02 商品经营详情", description = "返回全部规格和只读库存，默认规格仍为ID最小的启用规格。动作提示仍须对应权限。")
    public Result<ProductDetail> product(
            @Parameter(description = "商品ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.detail(id), traceId);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @Permission("catalog:product:create")
    @Operation(summary = "P03 新增商品草稿", description = "状态固定draft；可附最多50个初始规格，其实存和占用均固定0，不接受库存字段。")
    public Result<ProductDetail> createProduct(
            @Valid @RequestBody ProductCreate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.createProduct(actor, input), traceId);
    }

    @PatchMapping("/products/{id}")
    @Permission("catalog:product:update")
    @Operation(summary = "P04 修改商品资料", description = "完整替换资料并比较更新时间；不接受状态、规格、库存或历史订单字段；在售商品继续满足上架资料校验。")
    public Result<ProductDetail> updateProduct(
            @Parameter(description = "商品ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody ProductUpdate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.updateProduct(actor, id, input), traceId);
    }

    @PutMapping("/products/{id}/status")
    @Permission("catalog:product:status")
    @Operation(summary = "P05 设置商品上下架", description = "active须启用分类、有效主图、至少一个合法启用规格；0库存可上架。inactive不影响历史成交。比较更新时间。")
    public Result<ProductDetail> setProductStatus(
            @Parameter(description = "商品ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody ProductStatus input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.setProductStatus(actor, id, input), traceId);
    }

    @PostMapping("/products/{productId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    @Permission("catalog:variant:create")
    @Operation(summary = "V01 新增零库存规格", description = "实存和占用固定0；单买价为正整数分，拼单价可空且不高于单买价。")
    public Result<Variant> createVariant(
            @Parameter(description = "商品ID，正整数字符串", required = true) @PathVariable(name = "productId") String productId,
            @Valid @RequestBody VariantCreate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.createVariant(actor, productId, input), traceId);
    }

    @PatchMapping("/variants/{id}")
    @Permission("catalog:variant:update")
    @Operation(summary = "V02 修改规格名称和价格", description = "比较规格更新时间；不接受启用状态和库存字段。价格变更不追改订单快照。")
    public Result<Variant> updateVariant(
            @Parameter(description = "规格ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody VariantUpdate input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.updateVariant(actor, id, input), traceId);
    }

    @PutMapping("/variants/{id}/enabled")
    @Permission("catalog:variant:status")
    @Operation(summary = "V03 设置规格启停", description = "比较更新时间；停用不删除历史引用，无启用规格时商品不再对App有效。")
    public Result<Variant> setVariantEnabled(
            @Parameter(description = "规格ID，正整数字符串", required = true) @PathVariable(name = "id") String id,
            @Valid @RequestBody VariantEnabled input,
            @Parameter(hidden = true) @AuthenticationPrincipal AuthenticatedUser actor,
            @Parameter(hidden = true) @RequestAttribute(name = TraceIdFilter.ATTRIBUTE_NAME, required = false) String traceId) {
        return Result.ok(catalog.setVariantEnabled(actor, id, input), traceId);
    }
}
