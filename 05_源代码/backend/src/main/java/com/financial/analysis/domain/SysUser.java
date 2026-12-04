package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：sys_user
 */
@Data
public class SysUser {

    /** 用户主键 */
    private Long userId;
    /** 登录账号 */
    private String username;
    /** 密码哈希（BCrypt等加盐哈希） */
    private String passwordHash;
    /** 用户姓名 */
    private String realName;
    /** 角色编码 */
    private String roleCode;
    /** 所属部门 */
    private String department;
    /** 电子邮箱 */
    private String email;
    /** 手机号码 */
    private String phone;
    /** 状态：1正常，0停用 */
    private Integer status;
    /** 连续登录失败次数，仅记录不锁定 */
    private Integer failCount;
    /** 最近登录时间 */
    private java.time.LocalDateTime lastLoginAt;
    /** 密码最近修改时间 */
    private java.time.LocalDateTime passwordChangedAt;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
    /** 更新时间 */
    private java.time.LocalDateTime updatedAt;
}
