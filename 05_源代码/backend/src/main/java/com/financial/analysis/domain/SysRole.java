package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_role
 */
@Data
public class SysRole {

    /** 角色编码 */
    private String roleCode;
    /** 角色名称 */
    private String roleName;
    /** 角色权限说明 */
    private String description;
    /** 状态：1启用，0停用 */
    private Integer status;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
