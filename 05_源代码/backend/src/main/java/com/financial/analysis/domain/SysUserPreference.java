package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_user_preference
 */
@Data
public class SysUserPreference {

    /** 用户主键 */
    private Long userId;
    /** 默认公司 */
    private Long defaultCompanyId;
    /** 默认起始年度 */
    private Integer defaultStartYear;
    /** 默认结束年度 */
    private Integer defaultEndYear;
    /** 自定义分析展示方式 */
    private String analysisDisplayMode;
    /** 站内消息开关，站内消息必达 */
    private Integer notifyInapp;
    /** 邮件提醒开关 */
    private Integer notifyEmail;
    /** 短信提醒开关 */
    private Integer notifySms;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
