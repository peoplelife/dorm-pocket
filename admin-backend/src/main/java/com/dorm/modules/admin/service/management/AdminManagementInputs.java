package com.dorm.modules.admin.service.management;

import com.dorm.business.error.BusinessException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

/** Bounded, explicit input rules shared by the new management endpoints. */
public final class AdminManagementInputs {
    private AdminManagementInputs() {}

    public static long id(String value, String field) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}"))
            throw BusinessException.field(field, "必须是正整数ID字符串");
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException failure) {
            throw BusinessException.field(field, "ID超出范围");
        }
    }

    public static Long optionalId(String value, String field) {
        return value == null || value.isBlank() ? null : id(value, field);
    }

    public static void page(int page, int pageSize) {
        if (page < 1) throw BusinessException.field("page", "页码必须大于0");
        if (pageSize < 1 || pageSize > 50)
            throw BusinessException.field("pageSize", "每页条数必须在1至50之间");
    }

    public static String optional(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) return null;
        value = value.trim();
        if (value.length() > maxLength) throw BusinessException.field(field, "内容过长");
        return value;
    }

    public static String choice(String value, String field, Set<String> allowed) {
        value = optional(value, field, 100);
        if (value != null && !allowed.contains(value))
            throw BusinessException.field(field, "选项不正确");
        return value;
    }

    public static LocalDateTime utc(Instant value) {
        return value == null ? null : LocalDateTime.ofInstant(value, ZoneOffset.UTC);
    }

    public static void period(Instant from, Instant to) {
        if (from != null && to != null && from.isAfter(to))
            throw BusinessException.field("createdTo", "结束时间不得早于开始时间");
    }
}
