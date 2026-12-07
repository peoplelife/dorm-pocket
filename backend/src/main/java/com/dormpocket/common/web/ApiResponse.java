package com.dormpocket.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import org.slf4j.MDC;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record ApiResponse<T>(
        @Schema(title = "业务状态码", description = "成功为 OK，失败为稳定的业务错误码", example = "OK", requiredMode = Schema.RequiredMode.REQUIRED)
        String code,
        @Schema(title = "提示消息", description = "客户端可展示的说明", example = "操作成功", requiredMode = Schema.RequiredMode.REQUIRED)
        String message,
        @Schema(title = "响应数据", description = "各接口定义的业务数据；无数据时为 null", nullable = true, requiredMode = Schema.RequiredMode.REQUIRED)
        T data,
        @Schema(title = "请求追踪 ID", description = "与 X-Request-Id 响应头一致", requiredMode = Schema.RequiredMode.REQUIRED)
        String requestId
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>("OK", "操作成功", data, MDC.get(RequestIdFilter.KEY));
    }
}
