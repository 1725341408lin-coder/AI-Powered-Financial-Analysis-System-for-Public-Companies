package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：company_info
 */
@Data
public class CompanyInfo {

    /** 公司主键 */
    private Long companyId;
    /** 证券代码 */
    private String stockCode;
    /** 公司名称 */
    private String companyName;
    /** 所属行业编码 */
    private String industryCode;
    /** 所属行业名称 */
    private String industryName;
    /** 上市板块 */
    private String listingBoard;
    /** 上市日期 */
    private java.time.LocalDate listingDate;
    /** 注册地址 */
    private String registeredAddress;
    /** 主营业务，上限500字 */
    private String mainBusiness;
    /** 报告披露周期 */
    private String reportCycle;
    /** 状态：1正常，0停用 */
    private Integer status;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
