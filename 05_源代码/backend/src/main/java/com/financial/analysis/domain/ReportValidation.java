package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：report_validation
 */
@Data
public class ReportValidation {

    /** 校验结果主键 */
    private Long validationId;
    /** 导入批次 */
    private Long batchId;
    /** 公司主键 */
    private Long companyId;
    /** 校验报告日期 */
    private java.time.LocalDate reportDate;
    /** 主报告 */
    private Long primaryReportId;
    /** 关联报告 */
    private Long relatedReportId;
    /** 校验规则编码 */
    private String ruleCode;
    /** 校验规则名称 */
    private String ruleName;
    /** 规则级别：ERROR强校验/WARNING预警 */
    private String ruleLevel;
    /** 结果：PASSED/FAILED/SKIPPED */
    private String validationStatus;
    /** 期望金额 */
    private java.math.BigDecimal expectedAmount;
    /** 实际金额 */
    private java.math.BigDecimal actualAmount;
    /** 差异金额 */
    private java.math.BigDecimal differenceAmount;
    /** 校验说明 */
    private String message;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
