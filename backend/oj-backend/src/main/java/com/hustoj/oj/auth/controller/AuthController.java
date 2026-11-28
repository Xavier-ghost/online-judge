package com.hustoj.oj.auth.controller;

import com.hustoj.oj.auth.dto.AuthResponse;
import com.hustoj.oj.auth.dto.LoginRequest;
import com.hustoj.oj.auth.dto.RegisterRequest;
import com.hustoj.oj.auth.service.AuthService;
import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.user.dto.UserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService authService;

  @PostMapping("/login")
  public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    return ApiResponse.ok(authService.login(request));
  }

  @PostMapping("/register")
  public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
    return ApiResponse.ok(authService.register(request));
  }

  @GetMapping("/me")
  public ApiResponse<UserView> me(@AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(authService.currentUser(principal));
  }
}

