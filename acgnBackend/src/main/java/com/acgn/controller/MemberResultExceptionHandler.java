package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.common.UnauthorizedException;
import com.acgn.controller.admin.AdminMemberPlanController;
import com.acgn.controller.admin.AdminPayOrderController;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {
        MemberController.class,
        AdminMemberPlanController.class,
        AdminPayOrderController.class,
        MemberOrderController.class,
        MemberPayController.class,
        MemberPointsController.class,
        PortalMemberConfigController.class
})
public class MemberResultExceptionHandler {

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValidation(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException) {
            MethodArgumentNotValidException manve = (MethodArgumentNotValidException) ex;
            String message = manve.getBindingResult().getFieldErrors().stream()
                    .map(this::resolveFieldError)
                    .collect(Collectors.joining("; "));
            return Result.error(400, message);
        }
        BindException bindException = (BindException) ex;
        String message = bindException.getFieldErrors().stream()
                .map(this::resolveFieldError)
                .collect(Collectors.joining("; "));
        return Result.error(400, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        return Result.error(400, message);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public Result<Void> handleUnauthorized(UnauthorizedException ex) {
        return Result.error(401, ex.getMessage());
    }

    @ExceptionHandler(NoSuchElementException.class)
    public Result<Void> handleNotFound(NoSuchElementException ex) {
        return Result.error(404, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException ex) {
        return Result.error(400, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleDefault(Exception ex) {
        log.error("member api error", ex);
        return Result.error(500, "服务器内部错误");
    }

    private String resolveFieldError(FieldError fieldError) {
        if (fieldError == null) {
            return "参数不合法";
        }
        if (fieldError.getDefaultMessage() != null && !fieldError.getDefaultMessage().trim().isEmpty()) {
            return fieldError.getDefaultMessage();
        }
        return fieldError.getField() + " 参数不合法";
    }
}
