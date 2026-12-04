package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：analysis_task
 */
@Data
public class AnalysisTask {

    /** 任务主键 */
    private Long taskId;
    /** 任务编号 */
    private String taskNo;
    /** 发起人 */
    private Long userId;
    /** 分析方案 */
    private Long planId;
    /** 分析公司 */
    private Long companyId;
    /** 任务类型：CUSTOM/PROFITABILITY/OVERALL/COMPARE/SCORE */
    private String taskType;
    /** 起始年度 */
    private Integer yearStart;
    /** 结束年度 */
    private Integer yearEnd;
    /** 执行引擎：SQL/HADOOP */
    private String engineType;
    /** 外部引擎作业ID */
    private String engineJobId;
    /** 状态：DRAFT/QUEUED/RUNNING/SUCCESS/FAILED/CANCELLED */
    private String status;
    /** 执行进度百分比 */
    private java.math.BigDecimal progress;
    /** 已重试次数 */
    private Integer retryCount;
    /** 失败原因 */
    private String errorMessage;
    /** 开始时间 */
    private java.time.LocalDateTime startedAt;
    /** 完成时间 */
    private java.time.LocalDateTime finishedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
