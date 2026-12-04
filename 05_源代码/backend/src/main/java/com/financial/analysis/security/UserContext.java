package com.financial.analysis.security;

import com.financial.analysis.common.Constants;

/**
 * 请求线程内保存当前登录用户，业务代码统一通过 UserContext.get() 获取。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser u = HOLDER.get();
        return u == null ? Constants.ANONYMOUS_USER_ID : u.getUserId();
    }

    public static String getRoleCode() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getRoleCode();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
