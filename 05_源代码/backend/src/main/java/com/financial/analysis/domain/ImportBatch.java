package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：import_batch
 */
@Data
public class ImportBatch {

    /** 导入批次主键 */
    private Long batchId;
    /** 导入批次编号 */
    private String batchNo;
    /** 公司主键 */
    private Long companyId;
    /** 导入年度 */
    private Integer reportYear;
    /** 操作人 */
    private Long operatorId;
    /** 状态：PENDING/PARSING/PARTIAL_SUCCESS/SUCCESS/FAILED */
    private String status;
    /** 总行数 */
    private Integer totalRows;
    /** 成功行数 */
    private Integer successRows;
    /** 失败行数 */
    private Integer failedRows;
    /** 错误报告文件路径 */
    private String errorReportPath;
    /** 开始时间 */
    private java.time.LocalDateTime startedAt;
    /** 完成时间 */
    private java.time.LocalDateTime completedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
