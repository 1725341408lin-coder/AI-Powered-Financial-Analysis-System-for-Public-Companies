package com.financial.analysis.module.auth.service;

import com.financial.analysis.domain.SysUser;
import com.financial.analysis.module.auth.dto.LoginRequest;
import com.financial.analysis.module.auth.dto.LoginResponse;
import com.financial.analysis.module.auth.dto.RegisterRequest;

public interface AuthService {

    /** 用户注册：账号唯一，密码 BCrypt 加盐哈希，默认普通用户角色 */
    void register(RegisterRequest request);

    /** 账号密码登录：校验通过返回令牌与用户资料 */
    LoginResponse login(LoginRequest request);

    /** 获取当前登录用户资料（不含密码哈希） */
    SysUser profile(Long userId);

    /** 修改当前用户密码 */
    void changePassword(Long userId, String newPassword);
}
