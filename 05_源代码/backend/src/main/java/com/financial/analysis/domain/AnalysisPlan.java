package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：analysis_plan
 */
@Data
public class AnalysisPlan {

    /** 方案主键 */
    private Long planId;
    /** 创建人 */
    private Long userId;
    /** 默认分析公司 */
    private Long companyId;
    /** 方案名称 */
    private String planName;
    /** 方案描述 */
    private String planDesc;
    /** 起始年度 */
    private Integer yearStart;
    /** 结束年度 */
    private Integer yearEnd;
    /** 共享范围：0私有，1共享 */
    private Integer shareScope;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
