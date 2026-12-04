package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_log
 */
@Data
public class SysLog {

    /** 日志主键 */
    private Long logId;
    /** 操作用户 */
    private Long userId;
    /** 功能模块编码 */
    private String moduleCode;
    /** 操作名称 */
    private String operation;
    /** 请求方法 */
    private String requestMethod;
    /** 请求地址 */
    private String requestUri;
    /** 请求参数摘要，敏感字段须脱敏 */
    private String requestParams;
    /** 关联业务类型 */
    private String bizType;
    /** 关联业务主键 */
    private String bizId;
    /** 变更前值 */
    private String oldValue;
    /** 变更后值 */
    private String newValue;
    /** 来源IP */
    private String ipAddress;
    /** 客户端信息 */
    private String userAgent;
    /** 结果：SUCCESS/FAILED */
    private String resultStatus;
    /** 失败原因 */
    private String errorMessage;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
