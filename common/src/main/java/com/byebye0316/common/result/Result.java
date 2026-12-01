package com.byebye0316.common.result;

import com.byebye0316.common.enums.ResultCode;

public record Result<T>(Integer code, String message, T data) {
    /**
     * 默认成功(无数据)
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 默认成功(有数据)
     */
    public static <T> Result<T> ok(T data) {
        return ok(
                ResultCode.SUCCESS,
                data
                 );
    }

    /**
     * 自定义成功状态
     */
    public static <T> Result<T> ok(
            ResultCode resultCode,
            T data) {
        return new Result<>(
                resultCode.getCode(),
                resultCode.getMessage(),
                data
        );
    }

    /**
     * 默认失败
     */
    public static Result<Void> fail() {
        return fail(ResultCode.SYSTEM_ERROR);
    }

    /**
     * 自定义失败
     */
    public static Result<Void> fail(ResultCode resultCode) {
        return new Result<>(
                resultCode.getCode(),
                resultCode.getMessage(),
                null
        );
    }

    /**
     * 自定义失败消息
     */
    public static Result<Void> fail(
            ResultCode resultCode,
            String message) {
        return new Result<>(
                resultCode.getCode(),
                message,
                null
        );
    }
}