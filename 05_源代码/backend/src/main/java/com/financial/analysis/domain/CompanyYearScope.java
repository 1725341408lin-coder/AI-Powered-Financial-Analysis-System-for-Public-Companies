package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：company_year_scope
 */
@Data
public class CompanyYearScope {

    /** 覆盖范围主键 */
    private Long scopeId;
    /** 公司主键 */
    private Long companyId;
    /** 覆盖年度 */
    private Integer reportYear;
    /** 是否需要资产负债表 */
    private Integer requireBs;
    /** 是否需要利润表 */
    private Integer requireIs;
    /** 是否需要现金流量表 */
    private Integer requireCf;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
