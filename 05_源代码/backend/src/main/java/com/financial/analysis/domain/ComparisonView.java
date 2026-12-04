package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：comparison_view
 */
@Data
public class ComparisonView {

    /** 对比视图主键 */
    private Long viewId;
    /** 创建人 */
    private Long userId;
    /** 视图名称 */
    private String viewName;
    /** 对比指标编码 */
    private String indicatorCode;
    /** 起始年度 */
    private Integer yearStart;
    /** 结束年度 */
    private Integer yearEnd;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
