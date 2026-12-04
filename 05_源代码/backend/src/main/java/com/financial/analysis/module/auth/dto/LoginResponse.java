package com.financial.analysis.module.auth.dto;

import com.financial.analysis.domain.SysUser;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class LoginResponse {

    private String token;
    private SysUser user;

    public static LoginResponse of(String token, SysUser user) {
        LoginResponse r = new LoginResponse();
        r.setToken(token);
        // 任何接口均不返回密码哈希
        user.setPasswordHash(null);
        r.setUser(user);
        return r;
    }

    /** 兼容文档中 Result<Map{token,user}> 的形态 */
    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("token", token);
        m.put("user", user);
        return m;
    }
}
