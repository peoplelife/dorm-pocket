package com.dormpocket.common.web;

import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;

@Hidden
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<?>> business(ApiException error) {
        return response(error.status(), error.code(), error.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> bodyValidation(MethodArgumentNotValidException error) {
        var fields = error.getFieldErrors().stream()
                .map(field -> new FieldError(field.getField(), "INVALID_VALUE", "字段值不符合要求"))
                .toList();
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请检查输入内容", new ValidationDetails(fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<?>> invalidJson(HttpMessageNotReadableException error) {
        if (error.getMostSpecificCause() instanceof UnrecognizedPropertyException) {
            return response(HttpStatus.BAD_REQUEST, "UNKNOWN_FIELD", "请求包含未定义字段", null);
        }
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请求 JSON 格式或字段类型不正确", null);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ApiResponse<?>> invalidParameter(Exception error) {
        if (error instanceof HandlerMethodValidationException validation && validation.isForReturnValue()) {
            return unexpected(error);
        }
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "请检查请求参数", null);
    }

    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<ApiResponse<?>> databaseUnavailable() {
        return response(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE", "服务暂不可用，请稍后再试", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> unexpected(Exception error) {
        if (error instanceof ErrorResponse httpError && !httpError.getStatusCode().is5xxServerError()) {
            HttpStatus status = HttpStatus.valueOf(httpError.getStatusCode().value());
            var result = status == HttpStatus.NOT_FOUND
                    ? response(status, "RESOURCE_NOT_FOUND", "资源不存在", null)
                    : response(status, "VALIDATION_ERROR", "请求不符合接口要求", null);
            return new ResponseEntity<>(result.getBody(), httpError.getHeaders(), status);
        }
        log.error("Unhandled API error [{}], type={}", MDC.get(RequestIdFilter.KEY), error.getClass().getName());
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "系统异常，请稍后再试", null);
    }

    private static ResponseEntity<ApiResponse<?>> response(HttpStatus status, String code, String message, Object data) {
        return ResponseEntity.status(status).body(new ApiResponse<>(code, message, data, MDC.get(RequestIdFilter.KEY)));
    }

    record ValidationDetails(@Schema(title = "字段错误列表", description = "逐项列出校验不通过的字段") List<FieldError> fieldErrors) {}
    record FieldError(
            @Schema(title = "字段路径", description = "使用 JSON 字段名及数组索引") String field,
            @Schema(title = "字段错误码", description = "字段级错误标识") String code,
            @Schema(title = "错误提示", description = "安全的字段错误说明") String message
    ) {}
}
