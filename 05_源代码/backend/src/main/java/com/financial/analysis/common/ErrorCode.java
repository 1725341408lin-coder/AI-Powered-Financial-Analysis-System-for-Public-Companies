package com.financial.analysis.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务错误码。
 */
@Getter
@AllArgsConstructor
public enum ErrorCode {

    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    DUPLICATE(409, "资源已存在"),
    INTERNAL_ERROR(500, "系统内部错误");

    private final int code;
    private final String message;
}
