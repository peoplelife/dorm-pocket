package com.dorm.modules.admin.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "经营后台分页结果")
public record AdminPage<T>(
        @Schema(description = "当前页记录，不为空") List<T> list,
        @Schema(description = "分页信息") Pagination pagination) {

    public record Pagination(
            @Schema(description = "页码，从1开始") int page,
            @Schema(description = "每页记录数，默认20，最大50") int pageSize,
            @Schema(description = "符合条件的记录总数") long total,
            @Schema(description = "总页数；空集合时为0") int totalPages) {}

    public static <T> AdminPage<T> of(List<T> list, int page, int pageSize, long total) {
        if (page < 1 || pageSize < 1 || pageSize > 50 || total < 0) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        long pages = total / pageSize + (total % pageSize == 0 ? 0 : 1);
        return new AdminPage<>(List.copyOf(list),
                new Pagination(page, pageSize, total, (int) Math.min(Integer.MAX_VALUE, pages)));
    }
}
