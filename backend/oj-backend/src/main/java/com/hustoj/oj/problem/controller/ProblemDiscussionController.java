package com.hustoj.oj.problem.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ProblemSolutionCommentRequest;
import com.hustoj.oj.problem.dto.ProblemSolutionCreateRequest;
import com.hustoj.oj.problem.dto.ProblemSolutionView;
import com.hustoj.oj.problem.service.ProblemDiscussionService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/problems")
public class ProblemDiscussionController {
  private final ProblemDiscussionService discussionService;

  @GetMapping("/{id}/solutions")
  public ApiResponse<List<ProblemSolutionView>> listSolutions(
      @PathVariable Long id,
      @RequestParam(required = false) Long contestId,
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(discussionService.listSolutions(id, contestId, principal));
  }

  @PostMapping("/{id}/solutions")
  public ApiResponse<ProblemSolutionView> createSolution(
      @PathVariable Long id,
      @AuthenticationPrincipal UserPrincipal principal,
      @Valid @RequestBody ProblemSolutionCreateRequest request) {
    return ApiResponse.ok(discussionService.createSolution(id, principal, request));
  }

  @PostMapping("/solutions/{solutionId}/comments")
  public ApiResponse<ProblemSolutionView> addComment(
      @PathVariable Long solutionId,
      @AuthenticationPrincipal UserPrincipal principal,
      @Valid @RequestBody ProblemSolutionCommentRequest request) {
    return ApiResponse.ok(discussionService.addComment(solutionId, principal, request));
  }
}
