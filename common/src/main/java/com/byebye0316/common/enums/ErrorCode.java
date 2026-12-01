package com.byebye0316.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@RequiredArgsConstructor
@Getter
public enum ErrorCode {
    SYSTEM_ERROR(
            500,
            "系统错误！",
            HttpStatus.INTERNAL_SERVER_ERROR
    ), SUCCESS(
            200,
            "成功！",
            HttpStatus.OK
    ), PARAM_ERROR(
            400,
            "参数错误！",
            HttpStatus.BAD_REQUEST
    ), LOGIN_FAILED(
            400,
            "用户名或密码错误！",
            HttpStatus.BAD_REQUEST
    ), USER_EXISTS(
            409,
            "用户名已存在！",
            HttpStatus.CONFLICT
    ),     USER_DISABLED(
            403,
            "用户已被禁用！",
            HttpStatus.FORBIDDEN
    ), CAPTCHA_REQUIRED(
            428,
            "请输入图形验证码！",
            HttpStatus.PRECONDITION_REQUIRED
    ), CAPTCHA_ERROR(
            400,
            "验证码错误或已过期！",
            HttpStatus.BAD_REQUEST
    ), ACCOUNT_LOCKED(
            429,
            "登录失败次数过多，账号已锁定 10 分钟！",
            HttpStatus.TOO_MANY_REQUESTS
    );


    private final Integer code;
    private final String message;
    private final HttpStatus httpStatus;
}
