package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：indicator_alert
 */
@Data
public class IndicatorAlert {

    /** 预警主键 */
    private Long alertId;
    /** 财务指标 */
    private Long indicatorId;
    /** 阈值参数 */
    private Long paramId;
    /** 预警级别：INFO/WARNING/CRITICAL */
    private String alertLevel;
    /** 触发时阈值 */
    private java.math.BigDecimal thresholdValue;
    /** 触发时指标值 */
    private java.math.BigDecimal actualValue;
    /** 触发时规则快照 */
    private String ruleSnapshot;
    /** 预警说明，不含投资建议 */
    private String alertMessage;
    /** 状态：PENDING/ACKNOWLEDGED/RESOLVED */
    private String alertStatus;
    /** 触发时间 */
    private java.time.LocalDateTime triggeredAt;
    /** 处理人 */
    private Long handledBy;
    /** 处理时间 */
    private java.time.LocalDateTime handledAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
