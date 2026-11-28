package com.hustoj.oj.problem.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ProblemCreateRequest;
import com.hustoj.oj.problem.dto.ProblemView;
import com.hustoj.oj.problem.service.ProblemService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/problems")
@PreAuthorize("hasRole('ADMIN')")
public class ProblemAdminController {
  private final ProblemService problemService;

  @GetMapping
  public ApiResponse<List<ProblemView>> list(
      @AuthenticationPrincipal UserPrincipal principal,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String difficulty,
      @RequestParam(required = false) String tag,
      @RequestParam(required = false) Boolean visible,
      @RequestParam(required = false) String sort) {
    return ApiResponse.ok(problemService.listAdminProblems(keyword, difficulty, tag, visible, sort, principal));
  }

  @PostMapping
  public ApiResponse<ProblemView> create(
      @AuthenticationPrincipal UserPrincipal principal,
      @Valid @RequestBody ProblemCreateRequest request) {
    return ApiResponse.ok(problemService.createProblem(principal, request));
  }

  @PutMapping("/{id}")
  public ApiResponse<ProblemView> update(
      @AuthenticationPrincipal UserPrincipal principal,
      @PathVariable Long id,
      @Valid @RequestBody ProblemCreateRequest request) {
    return ApiResponse.ok(problemService.updateProblem(id, principal, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable Long id) {
    problemService.deleteProblem(id);
    return ApiResponse.ok();
  }

  @GetMapping("/export")
  public ApiResponse<List<ProblemCreateRequest>> exportProblems() {
    return ApiResponse.ok(problemService.exportProblems());
  }

  @PostMapping("/import")
  public ApiResponse<List<ProblemView>> importProblems(
      @AuthenticationPrincipal UserPrincipal principal,
      @RequestBody ProblemImportRequest request) {
    return ApiResponse.ok(problemService.importProblems(request.payload(), principal.id()));
  }

  public record ProblemImportRequest(String payload) {
  }
}
