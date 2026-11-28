package com.hustoj.oj.common.security;

public final class SecurityUtils {
  private SecurityUtils() {
  }

  public static boolean isAdmin(UserPrincipal user) {
    return user != null && "ADMIN".equals(user.role());
  }
}

