package com.dorm.modules.admin.error;

import com.dorm.business.error.BusinessException;
import com.dorm.common.response.Result;
import com.dorm.common.web.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.dorm.modules.admin.controller.management")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManagementExceptionAdvice {
    private static final Logger LOG = LoggerFactory.getLogger(ManagementExceptionAdvice.class);

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> unreadable(HttpMessageNotReadableException error, HttpServletRequest request) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof BusinessException business) return business(business, request);
        }
        return ResponseEntity.badRequest().body(Result.fail(400, "请求体格式不正确", null,
                String.valueOf(request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME))));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> business(BusinessException error, HttpServletRequest request) {
        ManagementError protocol = ManagementError.from(error.reason());
        String trace = String.valueOf(request.getAttribute(TraceIdFilter.ATTRIBUTE_NAME));
        // Error messages and request values may contain personal data; log only the reason.
        LOG.warn("Management request rejected reason={} traceId={}", error.reason(), trace);
        var response = ResponseEntity.status(protocol.httpStatus());
        if (protocol == ManagementError.RATE_LIMITED) response.header("Retry-After", "60");
        return response.body(Result.fail(protocol.code(), error.getMessage(), error.details(), trace));
    }
}
