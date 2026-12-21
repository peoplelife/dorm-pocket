package com.dorm.modules.app.web;

import com.dorm.common.web.TraceIdFilter;

import jakarta.servlet.http.HttpServletRequest;

public final class AppWeb {
    private AppWeb() {}

    public static String trace(HttpServletRequest request) {
        Object value = request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME);
        return value == null ? "" : value.toString();
    }
}
