package com.hustoj.oj.contest.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ContestAnnouncementCreateRequest;
import com.hustoj.oj.problem.dto.ContestAnnouncementView;
import com.hustoj.oj.problem.service.ProblemDiscussionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/contests")
@PreAuthorize("hasRole('ADMIN')")
public class ContestAnnouncementAdminController {
  private final ProblemDiscussionService discussionService;

  @PostMapping("/{id}/announcements")
  public ApiResponse<ContestAnnouncementView> create(
      @PathVariable Long id,
      @AuthenticationPrincipal UserPrincipal principal,
      @Valid @RequestBody ContestAnnouncementCreateRequest request) {
    return ApiResponse.ok(discussionService.createAnnouncement(id, principal, request));
  }
}
