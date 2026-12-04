package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：notification
 */
@Data
public class Notification {

    /** 通知主键 */
    private Long notificationId;
    /** 接收用户 */
    private Long userId;
    /** 关联指标预警 */
    private Long alertId;
    /** 关联系统公告 */
    private Long announcementId;
    /** 类型：ALERT/IMPORT/ANNOUNCEMENT/SYSTEM */
    private String notificationType;
    /** 消息标题 */
    private String title;
    /** 消息摘要 */
    private String content;
    /** 站内跳转地址 */
    private String relatedUrl;
    /** 是否已读：0否，1是 */
    private Integer isRead;
    /** 阅读时间 */
    private java.time.LocalDateTime readAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
