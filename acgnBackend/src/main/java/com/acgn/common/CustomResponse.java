package com.acgn.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通用响应包装类
 * 用于统一后端接口返回结果，包含状态码、提示信息和数据
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomResponse<T> {

    /** 状态码：200 表示成功，其他表示失败 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 响应数据，可以是任意类型 */
    private T data;

    /**
     * 成功（无数据）
     */
    public static <T> CustomResponse<T> success() {
        return new CustomResponse<>(200, "OK", null);
    }

    /**
     * 成功（带数据）
     */
    public static <T> CustomResponse<T> success(T data) {
        return new CustomResponse<>(200, "OK", data);
    }

    /**
     * 成功（自定义消息 + 数据）
     */
    public static <T> CustomResponse<T> success(String message, T data) {
        return new CustomResponse<>(200, message, data);
    }

    /**
     * 错误（只返回错误消息）
     */
    public static <T> CustomResponse<T> error(String message) {
        return new CustomResponse<>(500, message, null);
    }

    /**
     * 错误（自定义状态码 + 消息）
     */
    public static <T> CustomResponse<T> error(int code, String message) {
        return new CustomResponse<>(code, message, null);
    }

    public static <T> CustomResponse<T> fail(int code, String message) {
        CustomResponse<T> response = new CustomResponse<>();
        response.setCode(code);
        response.setMessage(message);
        response.setData(null);
        return response;
    }

    public static <T> CustomResponse<T> fail(String message) {
        return fail(400, message);
    }
}
