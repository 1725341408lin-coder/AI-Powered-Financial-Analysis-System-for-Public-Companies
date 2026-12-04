package com.financial.analysis.module.auth.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.Constants;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.domain.SysUser;
import com.financial.analysis.module.auth.dto.LoginRequest;
import com.financial.analysis.module.auth.dto.LoginResponse;
import com.financial.analysis.module.auth.dto.RegisterRequest;
import com.financial.analysis.mapper.SysUserMapper;
import com.financial.analysis.security.TokenProvider;
import com.financial.analysis.module.auth.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    public AuthServiceImpl(SysUserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           TokenProvider tokenProvider) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        // 登录账号唯一
        SysUser probe = new SysUser();
        probe.setUsername(request.getUsername());
        if (userMapper.count(probe) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE.getCode(), "登录账号已存在");
        }
        // 昵称（姓名）限三字以内，取首字作头像
        String realName = request.getRealName();
        if (realName == null || realName.isEmpty() || realName.length() > 3) {
            throw new BusinessException("姓名（昵称）需为 1-3 个字符");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(realName);
        // 一期默认普通用户角色，普通用户无法自行修改角色
        user.setRoleCode(Constants.Role.USER);
        user.setStatus(1);
        user.setFailCount(0);
        userMapper.insert(user);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        SysUser probe = new SysUser();
        probe.setUsername(request.getUsername());
        SysUser user = userMapper.selectList(probe).stream().findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "账号或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "账号已停用");
        }
        String token = tokenProvider.createToken(user.getUserId(), user.getUsername(), user.getRoleCode());
        return LoginResponse.of(token, user);
    }

    @Override
    public SysUser profile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        user.setPasswordHash(null);
        return user;
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String newPassword) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setPasswordHash(passwordEncoder.encode(newPassword));
        userMapper.updateById(update);
    }
}
