package com.hustoj.oj.problem.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ProblemStatisticsView;
import com.hustoj.oj.problem.dto.RankingView;
import com.hustoj.oj.problem.service.ProblemService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ProblemInsightsController {
  private final ProblemService problemService;

  @GetMapping("/me/stats")
  public ApiResponse<ProblemStatisticsView> stats(@AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(problemService.stats(principal));
  }

  @GetMapping("/rankings")
  public ApiResponse<RankingView> rankings(@RequestParam(required = false) String range) {
    return ApiResponse.ok(problemService.rankings(range));
  }
}
