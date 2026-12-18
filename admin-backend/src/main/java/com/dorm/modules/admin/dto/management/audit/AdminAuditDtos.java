package com.dorm.modules.admin.dto.management.audit;

import com.dorm.modules.admin.model.audit.OperationLogRow;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.ZoneOffset;

public final class AdminAuditDtos {
    private AdminAuditDtos() {}

    @Schema(description = "只读操作审计；摘要由服务端字段白名单生成")
    public record OperationLog(
            @Schema(description = "审计ID，十进制字符串") String id,
            @Schema(description = "服务端操作人引用，例如admin:1") String actorRef,
            @Schema(description = "操作时账号名快照") String actorName,
            @Schema(description = "动作标识") String action,
            @Schema(description = "对象类型") String objectType,
            @Schema(description = "对象ID；对象未确定时为空", nullable = true) String objectId,
            @Schema(description = "受控变更摘要") String summary,
            @Schema(description = "结果", allowableValues = {"success", "failed"}) String result,
            @Schema(description = "失败类别，成功为空", nullable = true) String failureCategory,
            @Schema(description = "追踪ID；无请求上下文时为空", nullable = true) String traceId,
            @Schema(description = "UTC发生时间") Instant createdAt) {
        public static OperationLog from(OperationLogRow row) {
            return new OperationLog(Long.toString(row.id()), row.actorRef(), row.actorName(), row.action(),
                    row.objectType(), row.objectId(), row.summary(), row.result(), row.failureCategory(),
                    row.traceId(), row.createdAt().toInstant(ZoneOffset.UTC));
        }
    }
}
