package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_dict
 */
@Data
public class SysDict {

    /** 字典主键 */
    private Long dictId;
    /** 字典类型编码 */
    private String dictType;
    /** 字典项编码 */
    private String itemCode;
    /** 字典项名称 */
    private String itemName;
    /** 排序号 */
    private Integer sortNo;
    /** 状态：1启用，0停用 */
    private Integer status;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
