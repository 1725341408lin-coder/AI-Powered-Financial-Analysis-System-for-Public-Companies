package com.financial.analysis.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterRequest {

    /** 登录账号 */
    @NotBlank(message = "登录账号不能为空")
    private String username;

    /** 登录密码 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 用户姓名（昵称，限三字以内，取首字作头像） */
    @NotBlank(message = "姓名不能为空")
    private String realName;
}
