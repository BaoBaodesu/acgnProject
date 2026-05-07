package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.UnauthorizedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.multipart.MultipartException;

import javax.servlet.http.HttpServletResponse;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.io.IOException;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    /**
     * SSE 等异步请求的 Accept 常为 text/event-stream，用 ResponseEntity 走协商会报 HttpMediaTypeNotAcceptableException，故直接写出 JSON。
     */
    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public void handleAsyncRequestTimeout(AsyncRequestTimeoutException ex, HttpServletResponse response) throws IOException {
        log.debug("异步请求超时（多为长连接；前端可对 SSE 做重连）", ex);
        response.setStatus(HttpStatus.REQUEST_TIMEOUT.value());
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), CustomResponse.error(408, "请求超时"));
    }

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

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<CustomResponse<Void>> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(CustomResponse.error(401, ex.getMessage()));
    }

    @ExceptionHandler({IllegalArgumentException.class, MultipartException.class})
    public ResponseEntity<CustomResponse<Void>> handleIllegalArgument(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(CustomResponse.error(400, ex.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<CustomResponse<Void>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(CustomResponse.error(404, ex.getMessage()));
    }

    @ExceptionHandler({IOException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<CustomResponse<Void>> handleIo(Exception ex) {
        log.warn("请求处理失败", ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(CustomResponse.error(400, "请求处理失败: " + ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<CustomResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.error("数据完整性约束异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CustomResponse.error(500, "数据完整性约束异常"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<CustomResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("权限不足", ex);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(CustomResponse.error(403, "不允许访问"));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<CustomResponse<Void>> handleRuntime(RuntimeException ex) {
        log.error("运行时异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CustomResponse.error(500, ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CustomResponse<Void>> handleGeneric(Exception ex) {
        log.error("未处理异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(CustomResponse.error(500, "服务器内部错误，请稍后再试"));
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
