package com.hustoj.oj.contest.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.contest.dto.ContestRankingView;
import com.hustoj.oj.contest.dto.ContestView;
import com.hustoj.oj.contest.service.ContestService;
import com.hustoj.oj.submission.dto.SubmissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/contests")
public class ContestController {
  private final ContestService contestService;

  @GetMapping
  public ApiResponse<List<ContestView>> list(@AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.listPublic(principal));
  }

  @GetMapping("/{id}")
  public ApiResponse<ContestView> get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.get(id, principal));
  }

  @PostMapping("/{id}/join")
  public ApiResponse<ContestView> join(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.join(id, principal));
  }

  @GetMapping("/{id}/ranking")
  public ApiResponse<ContestRankingView> ranking(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.ranking(id, principal));
  }

  @GetMapping("/{id}/submissions")
  public ApiResponse<List<SubmissionView>> submissions(
      @PathVariable Long id,
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.submissions(id, principal));
  }
}
