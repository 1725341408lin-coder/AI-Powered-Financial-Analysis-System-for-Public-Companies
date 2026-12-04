package com.financial.analysis.module.auth.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.SysUser;
import com.financial.analysis.module.auth.dto.LoginRequest;
import com.financial.analysis.module.auth.dto.LoginResponse;
import com.financial.analysis.module.auth.dto.PasswordRequest;
import com.financial.analysis.module.auth.dto.RegisterRequest;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户与认证模块：注册 / 登录 / 个人资料 / 修改密码。
 */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @PostMapping("/auth/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @GetMapping("/user/profile")
    public Result<SysUser> profile() {
        return Result.ok(authService.profile(UserContext.getUserId()));
    }

    @PutMapping("/user/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordRequest request) {
        authService.changePassword(UserContext.getUserId(), request.getPassword());
        return Result.ok();
    }
}
