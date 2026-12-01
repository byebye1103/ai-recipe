package com.byebye0316.core.auth.service;

import com.byebye0316.core.user.dto.User;

public interface AuthService {

    /**
     * 登录，返回 JWT。
     */
    String login(User.LoginRequest request);

    /**
     * 生成图形验证码，返回验证码 ID 与图片。
     */
    User.CaptchaVo captcha();

    /**
     * 注册，返回新用户 id。
     */
    String register(User.RegisterRequest request);

    /**
     * 当前登录用户上下文：基本信息 + 租户归属 + 平台身份标识。
     */
    User.ProfileVo me();
}
