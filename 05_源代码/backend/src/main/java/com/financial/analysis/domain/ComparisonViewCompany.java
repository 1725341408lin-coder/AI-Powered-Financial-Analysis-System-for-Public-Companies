package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：comparison_view_company
 */
@Data
public class ComparisonViewCompany {

    /** 视图公司主键 */
    private Long viewCompanyId;
    /** 对比视图 */
    private Long viewId;
    /** 公司主键 */
    private Long companyId;
    /** 展示顺序 */
    private Integer displayOrder;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
