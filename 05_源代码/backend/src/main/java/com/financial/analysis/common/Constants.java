package com.financial.analysis.common;

/**
 * 全局常量，避免魔法值散落各处。
 */
public final class Constants {

    private Constants() {
    }

    /** 分页单页条数上限 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 登录态上下文未命中的占位值 */
    public static final long ANONYMOUS_USER_ID = -1L;

    /** 角色编码 */
    public static final class Role {
        public static final String ADMIN = "admin";
        public static final String ANALYST = "analyst";
        public static final String DATA = "data";
        public static final String USER = "user";
        private Role() {
        }
    }

    /** 统一请求头字段名 */
    public static final String AUTH_HEADER = "Authorization";
    public static final String AUTH_PREFIX = "Bearer ";
}
