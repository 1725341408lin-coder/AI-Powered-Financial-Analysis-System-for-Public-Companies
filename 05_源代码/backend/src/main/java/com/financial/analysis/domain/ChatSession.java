package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：chat_session
 */
@Data
public class ChatSession {

    /** 会话主键 */
    private Long sessionId;
    /** 会话编号 */
    private String sessionNo;
    /** 所属用户 */
    private Long userId;
    /** 默认数据公司 */
    private Long companyId;
    /** 关联报表 */
    private Long reportId;
    /** 会话标题 */
    private String title;
    /** 数据起始年度 */
    private Integer yearStart;
    /** 数据结束年度 */
    private Integer yearEnd;
    /** 是否保存到历史会话：0否，1是 */
    private Integer isSaved;
    /** 消息轮次统计 */
    private Integer messageCount;
    /** 最近消息时间 */
    private java.time.LocalDateTime lastMessageAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
