package com.hustoj.oj.user.dto;

import com.hustoj.oj.user.entity.SysUser;
import java.time.LocalDateTime;

public record UserView(
    Long id,
    String username,
    String realName,
    String studentNo,
    String email,
    String role,
    String status,
    LocalDateTime createdAt,
    LocalDateTime lastLoginAt) {
  public static UserView from(SysUser user) {
    return new UserView(
        user.getId(),
        user.getUsername(),
        user.getRealName(),
        user.getStudentNo(),
        user.getEmail(),
        user.getRole(),
        user.getStatus(),
        user.getCreatedAt(),
        user.getLastLoginAt());
  }
}

