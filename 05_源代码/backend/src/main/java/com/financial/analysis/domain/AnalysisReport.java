package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：analysis_report
 */
@Data
public class AnalysisReport {

    /** 分析报告主键 */
    private Long reportFileId;
    /** 关联分析任务 */
    private Long taskId;
    /** 生成人 */
    private Long userId;
    /** 公司主键 */
    private Long companyId;
    /** 起始年度 */
    private Integer yearStart;
    /** 结束年度 */
    private Integer yearEnd;
    /** 报告模板编码 */
    private String templateCode;
    /** 导出文件路径 */
    private String filePath;
    /** 文件格式：WORD/PDF/EXCEL */
    private String fileFormat;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
