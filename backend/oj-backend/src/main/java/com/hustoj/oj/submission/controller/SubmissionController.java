package com.hustoj.oj.submission.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.submission.dto.SubmissionCreateRequest;
import com.hustoj.oj.submission.dto.SubmissionView;
import com.hustoj.oj.submission.service.SubmissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/submissions")
public class SubmissionController {
  private final SubmissionService submissionService;

  @GetMapping
  public ApiResponse<List<SubmissionView>> list(
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(submissionService.list(principal));
  }

  @GetMapping("/{id}")
  public ApiResponse<SubmissionView> detail(
      @PathVariable Long id,
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(submissionService.detail(id, principal, true));
  }

  @PostMapping
  public ApiResponse<SubmissionView> submit(
      @AuthenticationPrincipal UserPrincipal principal,
      @Valid @RequestBody SubmissionCreateRequest request,
      HttpServletRequest httpRequest) {
    return ApiResponse.ok(submissionService.submit(principal, request, httpRequest.getRemoteAddr()));
  }
}

