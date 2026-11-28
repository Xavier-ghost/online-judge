package com.hustoj.oj.problem.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.service.ProblemService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/favorites")
public class ProblemFavoriteController {
  private final ProblemService problemService;

  @GetMapping
  public ApiResponse<List<Long>> list(@AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(problemService.listFavoriteProblemIds(principal.id()));
  }

  @PostMapping("/{problemId}")
  public ApiResponse<Void> favorite(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long problemId) {
    problemService.favorite(principal.id(), problemId);
    return ApiResponse.ok();
  }

  @DeleteMapping("/{problemId}")
  public ApiResponse<Void> unfavorite(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long problemId) {
    problemService.unfavorite(principal.id(), problemId);
    return ApiResponse.ok();
  }
}
