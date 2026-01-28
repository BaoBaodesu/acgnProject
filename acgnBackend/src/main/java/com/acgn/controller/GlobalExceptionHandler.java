package com.acgn.controller;

import com.acgn.common.CustomResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MultipartException;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.io.IOException;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public CustomResponse<Void> handleValidation(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException) {
            MethodArgumentNotValidException manve = (MethodArgumentNotValidException) ex;
            String message = manve.getBindingResult().getFieldErrors().stream()
                    .map(this::formatFieldError)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining("; "));
            return CustomResponse.error(StringUtils.hasText(message) ? message : "请求参数校验失败");
        }
        BindException bind = (BindException) ex;
        String message = bind.getFieldErrors().stream()
                .map(this::formatFieldError)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining("; "));
        return CustomResponse.error(StringUtils.hasText(message) ? message : "请求参数校验失败");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public CustomResponse<Void> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining("; "));
        return CustomResponse.error(StringUtils.hasText(message) ? message : "请求参数不合法");
    }

    @ExceptionHandler({IllegalArgumentException.class, MultipartException.class})
    public CustomResponse<Void> handleIllegalArgument(Exception ex) {
        return CustomResponse.error(ex.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    public CustomResponse<Void> handleNotFound(NoSuchElementException ex) {
        return CustomResponse.error(404, ex.getMessage());
    }

    @ExceptionHandler({IOException.class, HttpMessageNotReadableException.class})
    public CustomResponse<Void> handleIo(Exception ex) {
        log.warn("请求处理失败", ex);
        return CustomResponse.error("请求处理失败: " + ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CustomResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("权限不足", ex);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(CustomResponse.error(403, "不允许访问"));
    }

    @ExceptionHandler(Exception.class)
    public CustomResponse<Void> handleGeneric(Exception ex) {
        log.error("未处理异常", ex);
        return CustomResponse.error("服务器内部错误，请稍后再试");
    }

    private String formatFieldError(FieldError error) {
        if (error == null) {
            return null;
        }
        String defaultMessage = error.getDefaultMessage();
        if (StringUtils.hasText(defaultMessage)) {
            return defaultMessage;
        }
        return error.getField() + " 参数不合法";
    }
}
