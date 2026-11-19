package com.xq.knowledge.common;

/** 统一接口响应 */
public record ApiResponse<T>(
        /**
         * 是否成功
         */
        boolean success,
        /**
         * 提示信息
         */
        String message,
        /**
         * 响应数据
         */
        T data
) {

    /** 成功响应 */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, "ok", data);
    }

    /** 失败响应 */
    public static <T> ApiResponse<T> fail(String message) {
        return new ApiResponse<>(false, message, null);
    }
}
