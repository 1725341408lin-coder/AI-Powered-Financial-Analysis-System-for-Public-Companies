package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：user_company_follow
 */
@Data
public class UserCompanyFollow {

    /** 关注主键 */
    private Long followId;
    /** 用户主键 */
    private Long userId;
    /** 公司主键 */
    private Long companyId;
    /** 展示顺序 */
    private Integer sortNo;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
