package com.hustoj.oj.problem.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hustoj.oj.common.exception.BusinessException;
import com.hustoj.oj.common.security.SecurityUtils;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.contest.entity.OjContest;
import com.hustoj.oj.contest.entity.OjContestProblem;
import com.hustoj.oj.contest.mapper.OjContestMapper;
import com.hustoj.oj.contest.mapper.OjContestProblemMapper;
import com.hustoj.oj.problem.dto.ContestAnnouncementCreateRequest;
import com.hustoj.oj.problem.dto.ContestAnnouncementView;
import com.hustoj.oj.problem.dto.ProblemSolutionCommentRequest;
import com.hustoj.oj.problem.dto.ProblemSolutionCreateRequest;
import com.hustoj.oj.problem.dto.ProblemSolutionView;
import com.hustoj.oj.problem.entity.OjContestAnnouncement;
import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.entity.OjProblemSolution;
import com.hustoj.oj.problem.entity.OjProblemSolutionComment;
import com.hustoj.oj.problem.mapper.OjContestAnnouncementMapper;
import com.hustoj.oj.problem.mapper.OjProblemMapper;
import com.hustoj.oj.problem.mapper.OjProblemSolutionCommentMapper;
import com.hustoj.oj.problem.mapper.OjProblemSolutionMapper;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProblemDiscussionService {
  private final OjProblemMapper problemMapper;
  private final OjContestMapper contestMapper;
  private final OjContestProblemMapper contestProblemMapper;
  private final OjProblemSolutionMapper solutionMapper;
  private final OjProblemSolutionCommentMapper commentMapper;
  private final OjContestAnnouncementMapper announcementMapper;
  private final SysUserMapper userMapper;

  public List<ProblemSolutionView> listSolutions(Long problemId, Long contestId, UserPrincipal principal) {
    ensureProblemExists(problemId);
    if (contestId != null) {
      ensureContestProblem(contestId, problemId);
    }
    boolean admin = SecurityUtils.isAdmin(principal);
    return solutionMapper.selectList(Wrappers.<OjProblemSolution>lambdaQuery()
            .eq(OjProblemSolution::getProblemId, problemId)
            .eq(contestId != null, OjProblemSolution::getContestId, contestId)
            .eq(!admin, OjProblemSolution::getVisible, true)
            .orderByDesc(OjProblemSolution::getOfficial)
            .orderByDesc(OjProblemSolution::getCreatedAt))
        .stream()
        .map(solution -> toSolutionView(solution, admin))
        .toList();
  }

  @Transactional
  public ProblemSolutionView createSolution(Long problemId, UserPrincipal principal, ProblemSolutionCreateRequest request) {
    OjProblem problem = ensureProblemExists(problemId);
    if (!problem.getVisible() && !SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    if (request.contestId() != null) {
      ensureContestProblem(request.contestId(), problemId);
    }
    OjProblemSolution solution = new OjProblemSolution();
    solution.setProblemId(problemId);
    solution.setContestId(request.contestId());
    solution.setUserId(principal.id());
    solution.setTitle(request.title().trim());
    solution.setContentMd(request.contentMd());
    solution.setSourceCode(StringUtils.hasText(request.sourceCode()) ? request.sourceCode() : "");
    solution.setLanguage(StringUtils.hasText(request.language()) ? request.language().trim().toLowerCase(Locale.ROOT) : "");
    solution.setOfficial(Boolean.TRUE.equals(request.official()) && SecurityUtils.isAdmin(principal));
    solution.setVisible(true);
    solution.setCreatedAt(LocalDateTime.now());
    solution.setUpdatedAt(LocalDateTime.now());
    solutionMapper.insert(solution);
    return getSolution(solution.getId(), principal);
  }

  public ProblemSolutionView getSolution(Long solutionId, UserPrincipal principal) {
    OjProblemSolution solution = solutionMapper.selectById(solutionId);
    if (solution == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题解不存在");
    }
    boolean admin = SecurityUtils.isAdmin(principal);
    if (!solution.getVisible() && !admin) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题解不存在");
    }
    return toSolutionView(solution, admin);
  }

  @Transactional
  public ProblemSolutionView addComment(Long solutionId, UserPrincipal principal, ProblemSolutionCommentRequest request) {
    OjProblemSolution solution = solutionMapper.selectById(solutionId);
    if (solution == null || !Boolean.TRUE.equals(solution.getVisible())) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题解不存在");
    }
    OjProblemSolutionComment comment = new OjProblemSolutionComment();
    comment.setSolutionId(solutionId);
    comment.setUserId(principal.id());
    comment.setContentMd(request.contentMd());
    comment.setCreatedAt(LocalDateTime.now());
    commentMapper.insert(comment);
    return getSolution(solutionId, principal);
  }

  public List<ContestAnnouncementView> listAnnouncements(Long contestId, UserPrincipal principal) {
    OjContest contest = ensureContestExists(contestId);
    boolean admin = SecurityUtils.isAdmin(principal);
    return announcementMapper.selectList(Wrappers.<OjContestAnnouncement>lambdaQuery()
            .eq(OjContestAnnouncement::getContestId, contestId)
            .eq(!admin, OjContestAnnouncement::getVisible, true)
            .orderByDesc(OjContestAnnouncement::getPinned)
            .orderByDesc(OjContestAnnouncement::getCreatedAt))
        .stream()
        .map(item -> ContestAnnouncementView.of(item, publisherName(item.getPublishedBy())))
        .toList();
  }

  @Transactional
  public ContestAnnouncementView createAnnouncement(Long contestId, UserPrincipal principal, ContestAnnouncementCreateRequest request) {
    if (!SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "权限不足");
    }
    ensureContestExists(contestId);
    OjContestAnnouncement item = new OjContestAnnouncement();
    item.setContestId(contestId);
    item.setTitle(request.title().trim());
    item.setContentMd(request.contentMd());
    item.setPinned(Boolean.TRUE.equals(request.pinned()));
    item.setVisible(true);
    item.setPublishedBy(principal.id());
    item.setCreatedAt(LocalDateTime.now());
    item.setUpdatedAt(LocalDateTime.now());
    announcementMapper.insert(item);
    return ContestAnnouncementView.of(item, principal.realName() == null ? principal.username() : principal.realName());
  }

  private ProblemSolutionView toSolutionView(OjProblemSolution solution, boolean admin) {
    SysUser user = userMapper.selectById(solution.getUserId());
    List<ProblemSolutionView.CommentView> comments = commentMapper.selectList(Wrappers.<OjProblemSolutionComment>lambdaQuery()
            .eq(OjProblemSolutionComment::getSolutionId, solution.getId())
            .orderByAsc(OjProblemSolutionComment::getCreatedAt))
        .stream()
        .map(item -> new ProblemSolutionView.CommentView(
            item.getId(),
            item.getUserId(),
            publisherName(item.getUserId()),
            item.getContentMd(),
            item.getCreatedAt()))
        .toList();
    return ProblemSolutionView.of(solution, user == null ? "" : user.getUsername(), comments);
  }

  private OjProblem ensureProblemExists(Long problemId) {
    OjProblem problem = problemMapper.selectById(problemId);
    if (problem == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    return problem;
  }

  private OjContest ensureContestExists(Long contestId) {
    OjContest contest = contestMapper.selectById(contestId);
    if (contest == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
    }
    return contest;
  }

  private void ensureContestProblem(Long contestId, Long problemId) {
    ensureContestExists(contestId);
    long count = contestProblemMapper.selectCount(Wrappers.<OjContestProblem>lambdaQuery()
        .eq(OjContestProblem::getContestId, contestId)
        .eq(OjContestProblem::getProblemId, problemId));
    if (count == 0) {
      throw new BusinessException(HttpStatus.BAD_REQUEST, "题目未绑定到该竞赛");
    }
  }

  private String publisherName(Long userId) {
    SysUser user = userMapper.selectById(userId);
    return user == null ? "" : StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
  }
}
