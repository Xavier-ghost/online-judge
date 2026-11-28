package com.hustoj.oj.contest.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.contest.dto.ContestCreateRequest;
import com.hustoj.oj.contest.dto.ContestView;
import com.hustoj.oj.contest.service.ContestService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/contests")
@PreAuthorize("hasRole('ADMIN')")
public class ContestAdminController {
  private final ContestService contestService;

  @GetMapping
  public ApiResponse<List<ContestView>> list(@AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(contestService.listAdmin(principal));
  }

  @PostMapping
  public ApiResponse<ContestView> create(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ContestCreateRequest request) {
    return ApiResponse.ok(contestService.create(principal, request));
  }

  @PutMapping("/{id}")
  public ApiResponse<ContestView> update(
      @AuthenticationPrincipal UserPrincipal principal,
      @PathVariable Long id,
      @Valid @RequestBody ContestCreateRequest request) {
    return ApiResponse.ok(contestService.update(id, principal, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
    contestService.delete(id, principal);
    return ApiResponse.ok();
  }
}
