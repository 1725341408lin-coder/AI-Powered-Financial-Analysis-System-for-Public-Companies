package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：import_error
 */
@Data
public class ImportError {

    /** 错误主键 */
    private Long errorId;
    /** 导入批次 */
    private Long batchId;
    /** 关联报告 */
    private Long reportId;
    /** 源文件行号，标题行可为0 */
    private Integer sourceRowNo;
    /** 源数据列号，B列为2 */
    private Integer sourceColumnNo;
    /** 出错字段或科目 */
    private String fieldName;
    /** 错误编码 */
    private String errorCode;
    /** 失败原因 */
    private String errorMessage;
    /** 原始行数据JSON */
    private String rawData;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
