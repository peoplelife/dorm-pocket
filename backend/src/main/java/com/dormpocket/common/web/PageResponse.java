package com.dormpocket.common.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record PageResponse<T>(
        @Schema(title = "当前页数据", description = "无记录时返回空数组") List<T> items,
        @Schema(title = "页码", description = "从 1 开始", example = "1") int page,
        @Schema(title = "每页条数", description = "范围 1 至 100，默认 20", example = "20") int pageSize,
        @Schema(title = "总条数", description = "筛选条件下的记录总数") long total
) {}
