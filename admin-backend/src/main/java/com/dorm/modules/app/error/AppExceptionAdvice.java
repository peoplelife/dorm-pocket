package com.dorm.modules.app.error;

import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.dorm.common.response.Result;
import com.dorm.modules.app.web.AppWeb;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.HandlerMapping;

@RestControllerAdvice(basePackages = "com.dorm.modules.app")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AppExceptionAdvice {
    private static final Logger LOG = LoggerFactory.getLogger(AppExceptionAdvice.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> business(
            BusinessException error, HttpServletRequest request) {
        var response = ResponseEntity.status(AppError.from(error.reason()).status())
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON);
        if (AppError.from(error.reason()).code() == 42901) response.header("Retry-After", "60");
        return response.body(
                Result.fail(
                        AppError.from(error.reason()).code(),
                        error.getMessage(),
                        error.details(),
                        AppWeb.trace(request)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> validation(
            MethodArgumentNotValidException error, HttpServletRequest request) {
        var fields =
                error.getBindingResult().getFieldErrors().stream()
                        .map(f -> new BusinessException.Field(f.getField(), f.getDefaultMessage()))
                        .toList();
        return business(
                new BusinessException(
                        BusinessFailure.INVALID_INPUT,
                        "请求参数不正确",
                        new BusinessException.Fields(fields)),
                request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> unreadable(
            HttpMessageNotReadableException error, HttpServletRequest request) {
        logRejected(error, request);
        for (Throwable cause = error; cause != null; cause = cause.getCause())
            if (cause instanceof BusinessException dorm) return business(dorm, request);
        return business(BusinessException.of(BusinessFailure.INVALID_INPUT), request);
    }

    @ExceptionHandler({
        MissingRequestHeaderException.class,
        MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class,
        ConstraintViolationException.class,
        HandlerMethodValidationException.class,
        IllegalArgumentException.class
    })
    public ResponseEntity<Result<Void>> invalid(Exception error, HttpServletRequest request) {
        logRejected(error, request);
        return business(BusinessException.of(BusinessFailure.INVALID_INPUT), request);
    }

    private void logRejected(Exception error, HttpServletRequest request) {
        // 仅记录路由模板，避免原始URL、异常消息或正文泄露验证码、密码和邀请码。
        Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        LOG.warn(
                "App request rejected method={} route={} type={} traceId={}",
                request.getMethod(),
                route == null ? "unmatched" : route,
                error.getClass().getSimpleName(),
                AppWeb.trace(request));
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Result<Void>> unsupportedMedia(
            Exception error, HttpServletRequest request) {
        return ResponseEntity.status(415)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(Result.fail(415, "请求正文必须使用application/json", null, AppWeb.trace(request)));
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Result<Void>> unacceptable(Exception error, HttpServletRequest request) {
        return ResponseEntity.status(406)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(Result.fail(406, "接口仅提供JSON响应", null, AppWeb.trace(request)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unexpected(Exception error, HttpServletRequest request) {
        LOG.error(
                "App service failure type={} traceId={}",
                error.getClass().getSimpleName(),
                AppWeb.trace(request));
        return business(BusinessException.of(BusinessFailure.INTERNAL_ERROR), request);
    }

    @ExceptionHandler({
        org.springframework.dao.DataAccessResourceFailureException.class,
        org.springframework.dao.TransientDataAccessException.class,
        org.springframework.transaction.TransactionException.class
    })
    public ResponseEntity<Result<Void>> unavailable(Exception error, HttpServletRequest request) {
        return business(BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE), request);
    }
}
