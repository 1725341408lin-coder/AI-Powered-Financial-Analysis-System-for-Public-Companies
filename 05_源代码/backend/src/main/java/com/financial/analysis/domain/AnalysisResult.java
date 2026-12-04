package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：analysis_result
 */
@Data
public class AnalysisResult {

    /** 结果主键 */
    private Long resultId;
    /** 分析任务 */
    private Long taskId;
    /** 分析方案 */
    private Long planId;
    /** 公司主键 */
    private Long companyId;
    /** 关联指标 */
    private Long indicatorId;
    /** 结果对应报告日期 */
    private java.time.LocalDate reportDate;
    /** 报告年度 */
    private Integer reportYear;
    /** 指标编码 */
    private String indicatorCode;
    /** 指标结果值 */
    private java.math.BigDecimal indicatorValue;
    /** 结果类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE */
    private String resultType;
    /** 图表、评分明细与结构化来源引用JSON */
    private String resultJson;
    /** 文本结论摘要 */
    private String conclusionText;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
