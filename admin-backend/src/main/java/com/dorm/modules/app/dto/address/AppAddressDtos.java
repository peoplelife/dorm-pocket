package com.dorm.modules.app.dto.address;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Set;

public final class AppAddressDtos {
    private AppAddressDtos() {}

    @Schema(name = "AppAddress")
    public record AddressResponse(
            @Schema(description = "地址ID，十进制字符串") String id,
            @Schema(description = "用户填写的宿舍楼名称") String buildingName,
            @Schema(description = "房间号，可空", nullable = true) String room,
            @Schema(description = "收货联系人") String recipientName,
            @Schema(description = "收货联系电话") String recipientPhone,
            @Schema(description = "是否默认地址") boolean isDefault,
            @Schema(description = "创建时间，UTC") Instant createdAt,
            @Schema(description = "修改时间，UTC") Instant updatedAt) {}

    @Schema(name = "AppAddressCreateRequest")
    public record CreateRequest(
            @Schema(description = "宿舍楼名称，trim后1至80字符", requiredMode = Schema.RequiredMode.REQUIRED)
                    String buildingName,
            @Schema(description = "房间号，最多40字符；空白为null", nullable = true) String room,
            @Schema(description = "收货人，trim后1至80字符", requiredMode = Schema.RequiredMode.REQUIRED)
                    String recipientName,
            @Schema(description = "联系电话，7至32字符", requiredMode = Schema.RequiredMode.REQUIRED)
                    String recipientPhone,
            @Schema(description = "是否默认，缺省false") boolean isDefault) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        public static CreateRequest from(JsonNode body) {
            object(body);
            return new CreateRequest(
                    text(body, "buildingName", 80, true),
                    text(body, "room", 40, false),
                    text(body, "recipientName", 80, true),
                    phone(text(body, "recipientPhone", 32, true)),
                    body.has("isDefault") ? bool(body.get("isDefault")) : false);
        }
    }

    @Schema(name = "AppAddressPatchRequest")
    public record PatchRequest(
            @Schema(description = "宿舍楼名称，省略不改，不允许null") String buildingName,
            @Schema(description = "房间号，省略不改，null或空白清空", nullable = true) String room,
            @Schema(description = "收货联系人，省略不改") String recipientName,
            @Schema(description = "联系电话，省略不改") String recipientPhone,
            @Schema(description = "默认状态，省略不改") Boolean isDefault,
            @Schema(hidden = true) Set<String> changedFields) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        public static PatchRequest from(JsonNode body) {
            object(body);
            if (body.isEmpty())
                throw new BusinessException(BusinessFailure.INVALID_INPUT, "至少修改一个地址字段");
            var fields = new java.util.HashSet<String>();
            body.fieldNames().forEachRemaining(fields::add);
            return new PatchRequest(
                    body.has("buildingName") ? text(body, "buildingName", 80, true) : null,
                    body.has("room") ? text(body, "room", 40, false) : null,
                    body.has("recipientName") ? text(body, "recipientName", 80, true) : null,
                    body.has("recipientPhone")
                            ? phone(text(body, "recipientPhone", 32, true))
                            : null,
                    body.has("isDefault") ? bool(body.get("isDefault")) : null,
                    Set.copyOf(fields));
        }
    }

    private static void object(JsonNode body) {
        if (body == null || !body.isObject())
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "地址参数必须为对象");
        Set<String> allowed =
                Set.of("buildingName", "room", "recipientName", "recipientPhone", "isDefault");
        body.fieldNames()
                .forEachRemaining(
                        name -> {
                            if (!allowed.contains(name))
                                throw new BusinessException(
                                        BusinessFailure.INVALID_INPUT, "包含不支持的地址字段");
                        });
    }

    private static String text(JsonNode body, String field, int max, boolean required) {
        JsonNode value = body.get(field);
        if (value == null || value.isNull()) {
            if (required)
                throw new BusinessException(BusinessFailure.INVALID_INPUT, field + "不能为空");
            return null;
        }
        if (!value.isTextual())
            throw new BusinessException(BusinessFailure.INVALID_INPUT, field + "必须是文本");
        String text = value.textValue().trim();
        if (text.length() > max || (required && text.isEmpty()))
            throw new BusinessException(BusinessFailure.INVALID_INPUT, field + "长度不正确");
        return text.isEmpty() ? null : text;
    }

    private static String phone(String text) {
        if (text.length() < 7 || !text.matches("[0-9 +()\\-]{7,32}"))
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "联系电话格式不正确");
        return text;
    }

    private static boolean bool(JsonNode value) {
        if (value == null || !value.isBoolean())
            throw new BusinessException(BusinessFailure.INVALID_INPUT, "isDefault必须为布尔值");
        return value.booleanValue();
    }
}
