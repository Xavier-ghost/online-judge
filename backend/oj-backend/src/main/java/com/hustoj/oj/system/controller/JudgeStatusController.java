package com.hustoj.oj.system.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.system.dto.JudgeStatusView;
import com.hustoj.oj.system.service.JudgeMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/judges")
public class JudgeStatusController {
  private final JudgeMonitorService judgeMonitorService;

  @GetMapping("/status")
  @PreAuthorize("hasRole('ADMIN')")
  public ApiResponse<JudgeStatusView> status() {
    return ApiResponse.ok(judgeMonitorService.status());
  }
}
