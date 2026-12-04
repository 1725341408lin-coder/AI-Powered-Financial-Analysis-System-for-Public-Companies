package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：chat_source
 */
@Data
public class ChatSource {

    /** 来源引用主键 */
    private Long sourceId;
    /** AI消息 */
    private Long messageId;
    /** 来源类型：REPORT_ITEM/INDICATOR/REPORT_TEXT */
    private String sourceType;
    /** 来源报告 */
    private Long reportId;
    /** 来源科目明细 */
    private Long reportItemId;
    /** 来源财务指标 */
    private Long indicatorId;
    /** 来源报告年度 */
    private Integer reportYear;
    /** 来源标签 */
    private String sourceLabel;
    /** 来源原文或数据摘要 */
    private String sourceExcerpt;
    /** 来源定位信息，如行列号或段落 */
    private String locator;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
