package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：report_item
 */
@Data
public class ReportItem {

    /** 科目明细主键 */
    private Long itemId;
    /** 关联报告 */
    private Long reportId;
    /** 标准科目定义 */
    private Long itemDefId;
    /** 科目编码快照 */
    private String itemCode;
    /** 科目名称快照 */
    private String itemName;
    /** 父级科目编码快照 */
    private String parentCode;
    /** 科目层级快照 */
    private Integer itemLevel;
    /** 原始金额或每股数值，空白保持NULL */
    private java.math.BigDecimal amount;
    /** 金额单位或元/股 */
    private String unit;
    /** 报告年度 */
    private Integer reportYear;
    /** 源文件行号 */
    private Integer sourceRowNo;
    /** 源数据列号，B列为2 */
    private Integer sourceColumnNo;
    /** 数据来源文件或说明 */
    private String source;
    /** 质量状态：VALID/EMPTY/INVALID/WARNING */
    private String qualityStatus;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
