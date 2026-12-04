package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：financial_indicator
 */
@Data
public class FinancialIndicator {

    /** 指标主键 */
    private Long indicatorId;
    /** 公司主键 */
    private Long companyId;
    /** 指标对应报告日期 */
    private java.time.LocalDate reportDate;
    /** 报告年度 */
    private Integer reportYear;
    /** 期间类型：Q1/H1/Q3/ANNUAL */
    private String reportType;
    /** 报表口径 */
    private String reportScope;
    /** 指标编码 */
    private String indicatorCode;
    /** 指标名称 */
    private String indicatorName;
    /** 指标值，无法计算时为NULL */
    private java.math.BigDecimal indicatorValue;
    /** 单位：%、倍、次等 */
    private String unit;
    /** 计算公式与口径 */
    private String calcFormula;
    /** 计算模型版本 */
    private String calcVersion;
    /** 计算状态：SUCCESS/FAILED */
    private String calcStatus;
    /** 计算完成时间 */
    private java.time.LocalDateTime calculatedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
