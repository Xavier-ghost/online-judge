package com.hustoj.oj.problem.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ProblemView;
import com.hustoj.oj.problem.service.ProblemService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/problems")
public class ProblemController {
  private final ProblemService problemService;

  @GetMapping
  public ApiResponse<List<ProblemView>> list(
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String difficulty,
      @RequestParam(required = false) String tag,
      @RequestParam(required = false) String solveStatus,
      @RequestParam(required = false) Boolean favoritesOnly,
      @RequestParam(required = false) String sort,
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(problemService.listPublicProblems(keyword, difficulty, tag, solveStatus, favoritesOnly, sort, principal));
  }

  @GetMapping("/{id}")
  public ApiResponse<ProblemView> get(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(problemService.getProblem(id, principal));
  }
}

