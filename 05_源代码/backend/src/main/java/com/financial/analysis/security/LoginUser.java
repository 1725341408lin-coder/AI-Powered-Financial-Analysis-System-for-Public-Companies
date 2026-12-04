package com.financial.analysis.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 当前登录用户上下文，由 LoginInterceptor 写入 ThreadLocal。
 */
@Getter
@AllArgsConstructor
public class LoginUser {

    private final Long userId;
    private final String username;
    private final String roleCode;
}
