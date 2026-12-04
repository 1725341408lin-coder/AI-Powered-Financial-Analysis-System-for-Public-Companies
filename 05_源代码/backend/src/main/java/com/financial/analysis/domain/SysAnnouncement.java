package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_announcement
 */
@Data
public class SysAnnouncement {

    /** 公告主键 */
    private Long announcementId;
    /** 发布人 */
    private Long publisherId;
    /** 公告标题 */
    private String title;
    /** 公告正文 */
    private String content;
    /** 状态：DRAFT/PUBLISHED/OFFLINE */
    private String status;
    /** 发布时间 */
    private java.time.LocalDateTime publishedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
