package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_param
 */
@Data
public class SysParam {

    /** 参数主键 */
    private Long paramId;
    /** 参数编码 */
    private String paramKey;
    /** 参数名称 */
    private String paramName;
    /** 参数值 */
    private String paramValue;
    /** 参数类型：STRING/NUMBER/BOOLEAN/JSON */
    private String paramType;
    /** 允许最小值 */
    private java.math.BigDecimal valueMin;
    /** 允许最大值 */
    private java.math.BigDecimal valueMax;
    /** 参数含义与取值说明 */
    private String description;
    /** 最近修改原因 */
    private String updateReason;
    /** 最近修改人 */
    private Long updatedBy;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
