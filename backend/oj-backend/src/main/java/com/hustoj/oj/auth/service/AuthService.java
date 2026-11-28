package com.hustoj.oj.auth.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hustoj.oj.auth.dto.AuthResponse;
import com.hustoj.oj.auth.dto.LoginRequest;
import com.hustoj.oj.auth.dto.RegisterRequest;
import com.hustoj.oj.common.exception.BusinessException;
import com.hustoj.oj.common.security.JwtTokenService;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.user.dto.UserView;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthService {
  private final SysUserMapper userMapper;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenService tokenService;

  public AuthResponse login(LoginRequest request) {
    SysUser user = findByUsername(request.username());
    if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
      throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码不正确");
    }
    if (!"ACTIVE".equals(user.getStatus())) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "账号已被禁用");
    }
    user.setLastLoginAt(LocalDateTime.now());
    userMapper.updateById(user);
    UserPrincipal principal = new UserPrincipal(user.getId(), user.getUsername(), user.getRole(), user.getRealName());
    return new AuthResponse(tokenService.generate(principal), UserView.from(user));
  }

  @Transactional
  public AuthResponse register(RegisterRequest request) {
    String username = request.username().trim();
    if (findByUsername(username) != null) {
      throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
    }
    SysUser user = new SysUser();
    user.setUsername(username);
    user.setPasswordHash(passwordEncoder.encode(request.password()));
    user.setRealName(defaultString(request.realName(), username));
    user.setStudentNo(defaultString(request.studentNo(), ""));
    user.setEmail(defaultString(request.email(), ""));
    user.setPhone("");
    user.setAvatarUrl("");
    user.setRole("STUDENT");
    user.setStatus("ACTIVE");
    user.setCreatedAt(LocalDateTime.now());
    user.setUpdatedAt(LocalDateTime.now());
    userMapper.insert(user);
    UserPrincipal principal = new UserPrincipal(user.getId(), user.getUsername(), user.getRole(), user.getRealName());
    return new AuthResponse(tokenService.generate(principal), UserView.from(user));
  }

  public UserView currentUser(UserPrincipal principal) {
    SysUser user = userMapper.selectById(principal.id());
    if (user == null) {
      throw new BusinessException(HttpStatus.UNAUTHORIZED, "登录信息已失效");
    }
    return UserView.from(user);
  }

  private SysUser findByUsername(String username) {
    return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
  }

  private static String defaultString(String value, String fallback) {
    return StringUtils.hasText(value) ? value.trim() : fallback;
  }
}

