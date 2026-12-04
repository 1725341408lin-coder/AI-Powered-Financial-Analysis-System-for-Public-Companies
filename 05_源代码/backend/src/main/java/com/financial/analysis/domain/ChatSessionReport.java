package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：chat_session_report
 */
@Data
public class ChatSessionReport {

    /** 会话报表主键 */
    private Long sessionReportId;
    /** 所属会话 */
    private Long sessionId;
    /** 关联报表 */
    private Long reportId;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
