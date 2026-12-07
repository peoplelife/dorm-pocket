package com.dormpocket.common.web;

import org.springframework.http.HttpStatus;

public final class Ids {
    private Ids() {}

    public static long parse(String id) {
        if (id != null && id.matches("[1-9][0-9]{0,18}")) {
            try {
                return Long.parseLong(id);
            } catch (NumberFormatException ignored) {
                // Outside the signed MySQL BIGINT range.
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "ID 须为有效的十进制字符串");
    }
}
