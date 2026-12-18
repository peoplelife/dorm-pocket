package com.dorm.modules.admin.dto.management.catalog;

import com.dorm.business.error.BusinessException;
import com.dorm.modules.admin.dto.management.ManagementJson;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class AdminCatalogDtos {
    private AdminCatalogDtos() {}

    /** Reject fields outside each write contract, including all inventory fields. */
    public interface WriteRequest {
        @JsonAnySetter
        default void unknownField(String name, JsonNode ignored) {
            throw BusinessException.field(name, "不支持的资料字段；库存请使用独立库存调整接口");
        }
    }

    @Schema(description = "新增分类；不接受库存或历史交易字段")
    public record CategoryCreate(
            @Schema(description = "分类名称，必填非空，最多64字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 64) String name,
            @Schema(description = "分类图标URL，可空；公开图片路径或HTTP(S) URL", nullable = true, maxLength = 2048)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) String iconUrl,
            @Schema(description = "排序，必填非负整数，越小越靠前", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) Integer sortOrder,
            @Schema(description = "是否启用，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.BooleanValue.class) @NotNull Boolean enabled) implements WriteRequest {}

    @Schema(description = "完整替换分类可编辑资料；乐观并发比较更新时间")
    public record CategoryUpdate(
            @Schema(description = "分类名称，必填非空，最多64字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 64) String name,
            @Schema(description = "分类图标URL，可空；null或省略清除图标", nullable = true, maxLength = 2048)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) String iconUrl,
            @Schema(description = "排序，必填非负整数", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) Integer sortOrder,
            @Schema(description = "是否启用，必填；停用不删除历史引用", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.BooleanValue.class) @NotNull Boolean enabled,
            @Schema(description = "上次读取的UTC更新时间，必填，须原样回传", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull Instant expectedUpdatedAt) implements WriteRequest {}

    @Schema(description = "规格初始资料；实存和占用固定为0")
    public record VariantCreate(
            @Schema(description = "规格名称，必填非空，最多120字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 120) String name,
            @Schema(description = "单买价，必填正整数分", minimum = "1", maximum = "2147483647", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(1) Integer priceCents,
            @Schema(description = "拼单价，可空正整数分；不高于单买价，null使用单买价", nullable = true, minimum = "1", maximum = "2147483647")
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @Min(1) Integer groupPriceCents,
            @Schema(description = "是否启用，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.BooleanValue.class) @NotNull Boolean enabled) implements WriteRequest {}

    @Schema(description = "新建商品草稿，可附初始规格；不接受状态和库存")
    public record ProductCreate(
            @Schema(description = "所属分类ID，必填十进制正整数字符串", type = "string", pattern = "[1-9][0-9]{0,18}", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotNull @Pattern(regexp = "[1-9][0-9]{0,18}") String categoryId,
            @Schema(description = "商品名称，必填非空，最多160字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 160) String name,
            @Schema(description = "单张商品主图URL，可空；上架前须提供有效图片URL", nullable = true, maxLength = 2048)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) String coverImageUrl,
            @Schema(description = "纯文本商品描述，可空，最多20000字符", nullable = true, maxLength = 20000)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 20000) String description,
            @Schema(description = "排序，必填非负整数", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) Integer sortOrder,
            @Schema(description = "初始规格，可省略或null；最多50项，每项库存固定0", nullable = true)
            @Size(max = 50) List<@NotNull @Valid VariantCreate> variants) implements WriteRequest {}

    @Schema(description = "完整替换商品可编辑资料；库存、状态和订单快照不在此契约")
    public record ProductUpdate(
            @Schema(description = "所属分类ID，必填十进制正整数字符串", type = "string", pattern = "[1-9][0-9]{0,18}", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotNull @Pattern(regexp = "[1-9][0-9]{0,18}") String categoryId,
            @Schema(description = "商品名称，必填非空，最多160字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 160) String name,
            @Schema(description = "单张主图URL，可空；null或省略清除，已上架商品必须有效", nullable = true, maxLength = 2048)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 2048) String coverImageUrl,
            @Schema(description = "纯文本描述，可空；null或省略清除，最多20000字符", nullable = true, maxLength = 20000)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @Size(max = 20000) String description,
            @Schema(description = "排序，必填非负整数", minimum = "0", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(0) Integer sortOrder,
            @Schema(description = "上次读取的UTC更新时间，必填，须原样回传", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull Instant expectedUpdatedAt) implements WriteRequest {}

    @Schema(description = "设置商品上架或下架；不支持通过此接口恢复草稿")
    public record ProductStatus(
            @Schema(description = "目标状态，必填；active上架、inactive下架", allowableValues = {"active", "inactive"}, requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotNull @Pattern(regexp = "active|inactive") String status,
            @Schema(description = "上次读取的UTC更新时间，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull Instant expectedUpdatedAt) implements WriteRequest {}

    @Schema(description = "修改规格名称与价格；不接受启用状态或库存")
    public record VariantUpdate(
            @Schema(description = "规格名称，必填非空，最多120字符", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.StringValue.class) @NotBlank @Size(max = 120) String name,
            @Schema(description = "单买价，必填正整数分", minimum = "1", maximum = "2147483647", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @NotNull @Min(1) Integer priceCents,
            @Schema(description = "拼单价，可空正整数分且不高于单买价；null或省略清除", nullable = true, minimum = "1", maximum = "2147483647")
            @JsonDeserialize(using = ManagementJson.IntegerValue.class) @Min(1) Integer groupPriceCents,
            @Schema(description = "上次读取的规格UTC更新时间，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull Instant expectedUpdatedAt) implements WriteRequest {}

    @Schema(description = "设置规格启停，保留历史交易引用")
    public record VariantEnabled(
            @Schema(description = "目标启用状态，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @JsonDeserialize(using = ManagementJson.BooleanValue.class) @NotNull Boolean enabled,
            @Schema(description = "上次读取的规格UTC更新时间，必填", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotNull Instant expectedUpdatedAt) implements WriteRequest {}

    @Schema(description = "分类经营资料，包含启用和停用项")
    public record Category(
            @Schema(description = "分类ID，非空十进制字符串") String id,
            @Schema(description = "分类名称，非空") String name,
            @Schema(description = "图标URL，可空", nullable = true) String iconUrl,
            @Schema(description = "非负排序值") int sortOrder,
            @Schema(description = "是否启用") boolean enabled,
            @Schema(description = "UTC创建时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空；更新时原样回传") Instant updatedAt) {}

    @Schema(description = "商品经营列表行")
    public record ProductSummary(
            @Schema(description = "商品ID，非空十进制字符串") String id,
            @Schema(description = "分类ID，非空十进制字符串") String categoryId,
            @Schema(description = "当前分类名称，非空") String categoryName,
            @Schema(description = "商品名称，非空") String name,
            @Schema(description = "主图URL，可空", nullable = true) String coverImageUrl,
            @Schema(description = "纯文本描述，可空", nullable = true) String description,
            @Schema(description = "商品状态", allowableValues = {"draft", "active", "inactive"}) String status,
            @Schema(description = "非负排序值") int sortOrder,
            @Schema(description = "UTC创建时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空") Instant updatedAt) {}

    @Schema(description = "商品经营详情及只读库存")
    public record ProductDetail(
            @Schema(description = "商品ID，非空十进制字符串") String id,
            @Schema(description = "分类ID，非空十进制字符串") String categoryId,
            @Schema(description = "当前分类名称，非空") String categoryName,
            @Schema(description = "商品名称，非空") String name,
            @Schema(description = "主图URL，可空", nullable = true) String coverImageUrl,
            @Schema(description = "纯文本描述，可空", nullable = true) String description,
            @Schema(description = "商品状态", allowableValues = {"draft", "active", "inactive"}) String status,
            @Schema(description = "非负排序值") int sortOrder,
            @Schema(description = "UTC创建时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空") Instant updatedAt,
            @Schema(description = "ID最小的启用规格ID，无启用规格时为null；售罄不切换", nullable = true) String defaultVariantId,
            @Schema(description = "全部规格，含停用项；按ID升序，非空数组") List<Variant> variants,
            @Schema(description = "状态层面的动作提示；仍须对应权限及执行时校验", allowableValues = {"update", "activate", "deactivate", "createVariant"}) List<String> allowedActions) {}

    @Schema(description = "规格资料及实时只读库存")
    public record Variant(
            @Schema(description = "规格ID，非空十进制字符串") String id,
            @Schema(description = "商品ID，非空十进制字符串") String productId,
            @Schema(description = "规格名称，非空") String name,
            @Schema(description = "单买价，正整数分") int priceCents,
            @Schema(description = "拼单价，可空；正整数分且不高于单买价", nullable = true) Integer groupPriceCents,
            @Schema(description = "是否启用") boolean enabled,
            @Schema(description = "实存，非负整数，只读") int onHandQuantity,
            @Schema(description = "占用，非负整数且不大于实存，只读") int reservedQuantity,
            @Schema(description = "可售，实存减占用，只读") int availableQuantity,
            @Schema(description = "UTC创建时间，非空") Instant createdAt,
            @Schema(description = "UTC更新时间，非空；库存操作也可能更新") Instant updatedAt) {}
}
