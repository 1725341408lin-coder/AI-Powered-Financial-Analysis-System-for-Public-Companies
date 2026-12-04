package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：statement_item_def
 */
@Data
public class StatementItemDef {

    /** 科目定义主键 */
    private Long itemDefId;
    /** 适用报表：BS/IS/CF */
    private String statementType;
    /** 标准科目编码 */
    private String itemCode;
    /** 标准科目名称 */
    private String itemName;
    /** 父级标准科目编码 */
    private String parentCode;
    /** 科目层级 */
    private Integer itemLevel;
    /** 报表分部名称 */
    private String sectionName;
    /** 源模板行号 */
    private Integer sourceRowNo;
    /** 展示顺序 */
    private Integer displayOrder;
    /** 默认单位 */
    private String defaultUnit;
    /** 数值语义：AMOUNT金额/PER_SHARE每股 */
    private String valueSemantics;
    /** 是否空标题行 */
    private Integer isSection;
    /** 是否合计或净额行 */
    private Integer isTotal;
    /** 状态：1启用，0停用 */
    private Integer status;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
