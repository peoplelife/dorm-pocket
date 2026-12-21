package com.dorm.business.shared;

import com.dorm.business.error.BusinessException;

public final class BusinessIds {
    private BusinessIds() {}

    public static long parse(String value) {
        if (value == null || !value.matches("[1-9][0-9]{0,18}"))
            throw BusinessException.field("id", "ID必须为十进制正整数字符串");
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            throw BusinessException.field("id", "ID超出范围");
        }
    }
}
