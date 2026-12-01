package com.byebye0316.core.auth.controller;

import com.byebye0316.core.user.dto.User;
import com.byebye0316.common.result.Result;
import com.byebye0316.core.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "认证", description = "登录、注册")
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "图形验证码", description = "返回验证码 ID 与 base64 图片，5 分钟有效")
    @GetMapping("/captcha")
    public Result<User.CaptchaVo> captcha() {
        return Result.ok(authService.captcha());
    }

    @Operation(summary = "登录", description = "用户名密码登录，失败 3 次后需验证码，5 次锁定 10 分钟")
    @PostMapping("/login")
    public Result<String> login(@Valid @RequestBody User.LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "当前用户上下文", description = "登录后调用：基本信息、租户归属与平台身份标识")
    @GetMapping("/me")
    public Result<User.ProfileVo> me() {
        return Result.ok(authService.me());
    }

    @Operation(summary = "注册", description = "注册新用户")
    @PostMapping("/register")
    public Result<String> register(@Valid @RequestBody User.RegisterRequest request) {
        return Result.ok(authService.register(request));
    }
}
