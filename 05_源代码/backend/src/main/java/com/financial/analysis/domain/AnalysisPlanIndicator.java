package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：analysis_plan_indicator
 */
@Data
public class AnalysisPlanIndicator {

    /** 方案指标主键 */
    private Long planItemId;
    /** 分析方案 */
    private Long planId;
    /** 指标编码 */
    private String indicatorCode;
    /** 展示顺序 */
    private Integer displayOrder;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
