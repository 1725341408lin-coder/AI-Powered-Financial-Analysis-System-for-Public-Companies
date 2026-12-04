package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：financial_report
 */
@Data
public class FinancialReport {

    /** 报告主键 */
    private Long reportId;
    /** 导入批次 */
    private Long batchId;
    /** 公司主键 */
    private Long companyId;
    /** 报告截止日期 */
    private java.time.LocalDate reportDate;
    /** 报告年度 */
    private Integer reportYear;
    /** 期间类型：Q1/H1/Q3/ANNUAL */
    private String reportType;
    /** 报表类型：BS资产负债表/IS利润表/CF现金流量表 */
    private String statementType;
    /** 报表口径：UNKNOWN/CONSOLIDATED/PARENT */
    private String reportScope;
    /** 数值口径：POINT时点/CUMULATIVE累计 */
    private String valueBasis;
    /** 数据状态：0草稿，1已归档 */
    private Integer dataStatus;
    /** 默认金额单位 */
    private String unit;
    /** 来源文件名 */
    private String sourceFileName;
    /** 来源文件路径 */
    private String sourceFilePath;
    /** 来源文件SHA-256 */
    private String sourceFileHash;
    /** 数据版本号 */
    private Integer versionNo;
    /** 导入人 */
    private Long importedBy;
    /** 归档时间 */
    private java.time.LocalDateTime archivedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
