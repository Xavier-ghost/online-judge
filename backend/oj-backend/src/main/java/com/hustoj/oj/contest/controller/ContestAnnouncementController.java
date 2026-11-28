package com.hustoj.oj.contest.controller;

import com.hustoj.oj.common.api.ApiResponse;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ContestAnnouncementView;
import com.hustoj.oj.problem.service.ProblemDiscussionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/contests")
public class ContestAnnouncementController {
  private final ProblemDiscussionService discussionService;

  @GetMapping("/{id}/announcements")
  public ApiResponse<List<ContestAnnouncementView>> list(
      @PathVariable Long id,
      @AuthenticationPrincipal UserPrincipal principal) {
    return ApiResponse.ok(discussionService.listAnnouncements(id, principal));
  }
}
