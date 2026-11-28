package com.hustoj.oj.contest.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustoj.oj.common.exception.BusinessException;
import com.hustoj.oj.common.security.SecurityUtils;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.contest.dto.ContestCreateRequest;
import com.hustoj.oj.contest.dto.ContestRankingView;
import com.hustoj.oj.contest.dto.ContestView;
import com.hustoj.oj.contest.entity.OjContest;
import com.hustoj.oj.contest.entity.OjContestMember;
import com.hustoj.oj.contest.entity.OjContestProblem;
import com.hustoj.oj.contest.mapper.OjContestMapper;
import com.hustoj.oj.contest.mapper.OjContestMemberMapper;
import com.hustoj.oj.contest.mapper.OjContestProblemMapper;
import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.mapper.OjProblemMapper;
import com.hustoj.oj.submission.entity.OjSubmission;
import com.hustoj.oj.submission.mapper.OjSubmissionMapper;
import com.hustoj.oj.submission.dto.SubmissionView;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ContestService {
  private final OjContestMapper contestMapper;
  private final OjContestProblemMapper contestProblemMapper;
  private final OjContestMemberMapper contestMemberMapper;
  private final OjProblemMapper problemMapper;
  private final OjSubmissionMapper submissionMapper;
  private final SysUserMapper userMapper;
  private final ObjectMapper objectMapper;

  public List<ContestView> listPublic(UserPrincipal principal) {
    var query = Wrappers.<OjContest>lambdaQuery().orderByDesc(OjContest::getCreatedAt);
    if (!SecurityUtils.isAdmin(principal)) {
      query.ne(OjContest::getStatus, "DRAFT");
    }
    return contestMapper.selectList(query)
        .stream()
        .map(contest -> toView(contest, principal))
        .toList();
  }

  public List<ContestView> listAdmin(UserPrincipal principal) {
    return listPublic(principal);
  }

  public ContestView get(Long id, UserPrincipal principal) {
    OjContest contest = loadContest(id);
    if (!SecurityUtils.isAdmin(principal) && "DRAFT".equalsIgnoreCase(contest.getStatus())) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
    }
    return toView(contest, principal);
  }

  @Transactional
  public ContestView create(UserPrincipal principal, ContestCreateRequest request) {
    if (!SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "权限不足");
    }
    String code = normalizeCode(request.contestCode(), request.title());
    if (contestMapper.selectOne(Wrappers.<OjContest>lambdaQuery().eq(OjContest::getContestCode, code)) != null) {
      throw new BusinessException(HttpStatus.CONFLICT, "竞赛编号已存在");
    }
    OjContest contest = new OjContest();
    fillContest(contest, request, principal.id());
    contest.setContestCode(code);
    contestMapper.insert(contest);
    replaceProblems(contest.getId(), request.problemIds(), request.problems());
    return get(contest.getId(), principal);
  }

  @Transactional
  public ContestView update(Long id, UserPrincipal principal, ContestCreateRequest request) {
    if (!SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "权限不足");
    }
    OjContest contest = loadContest(id);
    fillContest(contest, request, contest.getCreatedBy());
    contestMapper.updateById(contest);
    replaceProblems(contest.getId(), request.problemIds(), request.problems());
    return get(contest.getId(), principal);
  }

  @Transactional
  public void delete(Long id, UserPrincipal principal) {
    if (!SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "权限不足");
    }
    contestProblemMapper.delete(Wrappers.<OjContestProblem>lambdaQuery().eq(OjContestProblem::getContestId, id));
    contestMemberMapper.delete(Wrappers.<OjContestMember>lambdaQuery().eq(OjContestMember::getContestId, id));
    contestMapper.deleteById(id);
  }

  @Transactional
  public ContestView join(Long contestId, UserPrincipal principal) {
    OjContest contest = loadContest(contestId);
    if (contest.getStartTime() != null && contest.getStartTime().isAfter(LocalDateTime.now().plusMinutes(1))) {
      // allow early register
    }
    if (contestMemberMapper.selectOne(Wrappers.<OjContestMember>lambdaQuery()
            .eq(OjContestMember::getContestId, contestId)
            .eq(OjContestMember::getUserId, principal.id())) == null) {
      OjContestMember member = new OjContestMember();
      member.setContestId(contestId);
      member.setUserId(principal.id());
      member.setMemberRole("CONTESTANT");
      member.setJoinedAt(LocalDateTime.now());
      member.setStatus("REGISTERED");
      contestMemberMapper.insert(member);
    }
    return get(contestId, principal);
  }

  public ContestRankingView ranking(Long contestId, UserPrincipal principal) {
    OjContest contest = loadContest(contestId);
    if (!SecurityUtils.isAdmin(principal) && "DRAFT".equalsIgnoreCase(contest.getStatus())) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
    }
    LocalDateTime cutoff = rankingCutoff(contest);
    List<Long> problemIds = contestProblemMapper.selectList(Wrappers.<OjContestProblem>lambdaQuery()
            .eq(OjContestProblem::getContestId, contestId)
            .orderByAsc(OjContestProblem::getSortOrder))
        .stream()
        .map(OjContestProblem::getProblemId)
        .toList();
    if (problemIds.isEmpty()) {
      return new ContestRankingView(contest.getId(), contest.getContestCode(), contest.getTitle(),
          contestType(contest), isFrozen(contest), formatTime(contest.getFreezeAt()), List.of());
    }

    List<OjSubmission> submissions = submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery()
        .eq(OjSubmission::getContestId, contestId)
        .le(OjSubmission::getSubmittedAt, cutoff)
        .in(OjSubmission::getProblemId, problemIds)
        .orderByAsc(OjSubmission::getSubmittedAt));

    Map<Long, ContestScore> scored = new LinkedHashMap<>();
    Map<Long, Map<Long, ProblemScore>> perUser = new HashMap<>();
    for (OjSubmission submission : submissions) {
      perUser.computeIfAbsent(submission.getUserId(), ignored -> new HashMap<>());
      ContestScore score = scored.computeIfAbsent(submission.getUserId(), ignored -> new ContestScore());
      Map<Long, ProblemScore> problems = perUser.get(submission.getUserId());
      ProblemScore problemScore = problems.computeIfAbsent(submission.getProblemId(), ignored -> new ProblemScore());
      score.submissionCount++;
      if (problemScore.attempted == false) {
        problemScore.attempted = true;
        score.attemptedProblems++;
      }

      if ("ACM".equalsIgnoreCase(contest.getContestType())) {
        if (problemScore.solved) {
          continue;
        }
        if ("ACCEPTED".equals(submission.getStatus())) {
          problemScore.solved = true;
          score.acceptedProblems++;
          score.penaltyMinutes += minutesFromStart(contest, submission.getSubmittedAt()) + problemScore.wrongBeforeAccepted * 20;
        } else {
          problemScore.wrongBeforeAccepted++;
        }
      } else {
        int value = submission.getScore() == null ? 0 : submission.getScore();
        if (value > problemScore.bestScore) {
          score.totalScore += value - problemScore.bestScore;
          problemScore.bestScore = value;
          if (value > 0) {
            score.acceptedProblems++;
          }
        }
      }
    }

    List<ContestRankingView.Entry> entries = new ArrayList<>();
    for (Map.Entry<Long, ContestScore> entry : scored.entrySet()) {
      SysUser user = userMapper.selectById(entry.getKey());
      if (user == null) {
        continue;
      }
      ContestScore score = entry.getValue();
      double acceptanceRate = score.attemptedProblems == 0 ? 0.0 : (double) score.acceptedProblems / score.attemptedProblems;
      entries.add(new ContestRankingView.Entry(
          0,
          user.getId(),
          user.getUsername(),
          user.getRealName(),
          score.totalScore > 0 ? score.totalScore : score.acceptedProblems * 100,
          score.acceptedProblems,
          score.attemptedProblems,
          score.submissionCount,
          score.penaltyMinutes,
          acceptanceRate));
    }

    entries.sort((a, b) -> {
      if ("ACM".equalsIgnoreCase(contest.getContestType())) {
        int solvedDiff = Integer.compare(b.acceptedProblems(), a.acceptedProblems());
        if (solvedDiff != 0) return solvedDiff;
        int penaltyDiff = Integer.compare(a.penaltyMinutes(), b.penaltyMinutes());
        if (penaltyDiff != 0) return penaltyDiff;
        int submissionsDiff = Integer.compare(a.submissionCount(), b.submissionCount());
        if (submissionsDiff != 0) return submissionsDiff;
      } else {
        int scoreDiff = Integer.compare(b.totalScore(), a.totalScore());
        if (scoreDiff != 0) return scoreDiff;
        int penaltyDiff = Integer.compare(a.penaltyMinutes(), b.penaltyMinutes());
        if (penaltyDiff != 0) return penaltyDiff;
      }
      return a.username().compareToIgnoreCase(b.username());
    });
    List<ContestRankingView.Entry> ranked = new ArrayList<>();
    int rank = 1;
    for (ContestRankingView.Entry item : entries) {
      ranked.add(new ContestRankingView.Entry(
          rank++,
          item.userId(),
          item.username(),
          item.realName(),
          item.totalScore(),
          item.acceptedProblems(),
          item.attemptedProblems(),
          item.submissionCount(),
          item.penaltyMinutes(),
          item.acceptanceRate()));
    }
    return new ContestRankingView(
        contest.getId(),
        contest.getContestCode(),
        contest.getTitle(),
        contestType(contest),
        isFrozen(contest),
        formatTime(contest.getFreezeAt()),
        ranked);
  }

  public List<SubmissionView> submissions(Long contestId, UserPrincipal principal) {
    OjContest contest = loadContest(contestId);
    if (!SecurityUtils.isAdmin(principal) && "DRAFT".equalsIgnoreCase(contest.getStatus())) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
    }
    List<OjSubmission> submissions;
    if (principal != null && SecurityUtils.isAdmin(principal)) {
      submissions = submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery()
          .eq(OjSubmission::getContestId, contestId)
          .orderByDesc(OjSubmission::getSubmittedAt));
    } else if (principal != null) {
      submissions = submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery()
          .eq(OjSubmission::getContestId, contestId)
          .eq(OjSubmission::getUserId, principal.id())
          .orderByDesc(OjSubmission::getSubmittedAt));
    } else {
      return List.of();
    }
    return toSubmissionViews(submissions);
  }

  private ContestView toView(OjContest contest, UserPrincipal principal) {
    long memberCount = contestMemberMapper.selectCount(Wrappers.<OjContestMember>lambdaQuery()
        .eq(OjContestMember::getContestId, contest.getId()));
    boolean joined = principal != null && contestMemberMapper.selectOne(Wrappers.<OjContestMember>lambdaQuery()
        .eq(OjContestMember::getContestId, contest.getId())
        .eq(OjContestMember::getUserId, principal.id())) != null;
    boolean frozen = isFrozen(contest);
    List<ContestView.ContestProblemView> problems = contestProblemMapper.selectList(Wrappers.<OjContestProblem>lambdaQuery()
            .eq(OjContestProblem::getContestId, contest.getId())
            .orderByAsc(OjContestProblem::getSortOrder))
        .stream()
        .map(item -> {
          OjProblem problem = problemMapper.selectById(item.getProblemId());
          if (problem == null) {
            return null;
          }
          return new ContestView.ContestProblemView(
              problem.getId(),
              problem.getProblemCode(),
              problem.getTitle(),
              item.getScore(),
              item.getSortOrder());
        })
        .filter(Objects::nonNull)
        .toList();
    return ContestView.of(contest, memberCount, joined, frozen, problems);
  }

  private OjContest loadContest(Long id) {
    OjContest contest = contestMapper.selectById(id);
    if (contest == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
    }
    return contest;
  }

  private void replaceProblems(Long contestId, List<ContestCreateRequest.ContestProblemRequest> problems) {
    contestProblemMapper.delete(Wrappers.<OjContestProblem>lambdaQuery().eq(OjContestProblem::getContestId, contestId));
    List<ContestCreateRequest.ContestProblemRequest> list = problems == null ? List.of() : problems;
    int index = 1;
    for (ContestCreateRequest.ContestProblemRequest item : list) {
      if (item.problemId() == null) {
        continue;
      }
      OjContestProblem problem = new OjContestProblem();
      problem.setContestId(contestId);
      problem.setProblemId(item.problemId());
      problem.setScore(item.score() == null ? 100 : item.score());
      problem.setSortOrder(item.sortOrder() == null ? index : item.sortOrder());
      contestProblemMapper.insert(problem);
      index += 1;
    }
  }

  private void replaceProblems(Long contestId, List<Long> problemIds, List<ContestCreateRequest.ContestProblemRequest> problems) {
    if (problems != null && !problems.isEmpty()) {
      replaceProblems(contestId, problems);
      return;
    }
    contestProblemMapper.delete(Wrappers.<OjContestProblem>lambdaQuery().eq(OjContestProblem::getContestId, contestId));
    List<Long> ids = problemIds == null ? List.of() : problemIds;
    int index = 1;
    for (Long problemId : ids) {
      if (problemId == null) {
        continue;
      }
      OjContestProblem problem = new OjContestProblem();
      problem.setContestId(contestId);
      problem.setProblemId(problemId);
      problem.setScore(100);
      problem.setSortOrder(index++);
      contestProblemMapper.insert(problem);
    }
  }

  private void fillContest(OjContest contest, ContestCreateRequest request, Long createdBy) {
    contest.setContestCode(StringUtils.hasText(request.contestCode()) ? request.contestCode().trim() : normalizeCode(null, request.title()));
    contest.setTitle(request.title().trim());
    contest.setDescriptionMd(request.descriptionMd() == null ? "" : request.descriptionMd());
    contest.setStartTime(request.startTime());
    contest.setEndTime(request.endTime());
    contest.setFreezeAt(request.freezeAt());
    String contestType = StringUtils.hasText(request.contestType()) ? request.contestType().trim().toUpperCase(Locale.ROOT) : "ACM";
    contest.setContestType("IOI".equals(contestType) ? "IOI" : "ACM");
    contest.setStatus(StringUtils.hasText(request.status()) ? request.status().trim().toUpperCase(Locale.ROOT) : "DRAFT");
    contest.setCreatedBy(createdBy);
    contest.setUpdatedAt(LocalDateTime.now());
    if (contest.getCreatedAt() == null) {
      contest.setCreatedAt(LocalDateTime.now());
    }
  }

  private static String normalizeCode(String code, String title) {
    if (StringUtils.hasText(code)) {
      return code.trim();
    }
    String base = StringUtils.hasText(title) ? title.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_") : "CONTEST";
    return base.replaceAll("^_+|_+$", "") + "_" + Math.abs(title == null ? 0 : title.hashCode());
  }

  private List<SubmissionView> toSubmissionViews(List<OjSubmission> submissions) {
    return submissions.stream().map(this::toSubmissionView).toList();
  }

  private SubmissionView toSubmissionView(OjSubmission item) {
    SysUser user = userMapper.selectById(item.getUserId());
    OjProblem problem = problemMapper.selectById(item.getProblemId());
    return SubmissionView.from(
        item,
        problem == null ? "" : problem.getTitle(),
        user == null ? "" : user.getUsername(),
        parseTestCaseResults(item.getTestCaseResults()),
        false);
  }

  private List<SubmissionView.TestCaseResultView> parseTestCaseResults(String json) {
    if (!StringUtils.hasText(json)) {
      return List.of();
    }
    try {
      return objectMapper.readValue(json, new TypeReference<List<SubmissionView.TestCaseResultView>>() {});
    } catch (Exception error) {
      return List.of();
    }
  }

  private boolean isFrozen(OjContest contest) {
    return contest.getFreezeAt() != null
        && LocalDateTime.now().isAfter(contest.getFreezeAt())
        && (contest.getEndTime() == null || LocalDateTime.now().isBefore(contest.getEndTime()));
  }

  private LocalDateTime rankingCutoff(OjContest contest) {
    LocalDateTime now = LocalDateTime.now();
    if (contest.getEndTime() != null && now.isAfter(contest.getEndTime())) {
      return contest.getEndTime();
    }
    if (isFrozen(contest)) {
      return contest.getFreezeAt();
    }
    return now;
  }

  private String contestType(OjContest contest) {
    return StringUtils.hasText(contest.getContestType()) ? contest.getContestType().toUpperCase(Locale.ROOT) : "ACM";
  }

  private static String formatTime(LocalDateTime time) {
    return time == null ? null : time.toString();
  }

  private static int minutesFromStart(OjContest contest, LocalDateTime submittedAt) {
    if (contest.getStartTime() == null || submittedAt == null) {
      return 0;
    }
    long minutes = java.time.Duration.between(contest.getStartTime(), submittedAt).toMinutes();
    return (int) Math.max(0, minutes);
  }

  private static final class ContestScore {
    private int acceptedProblems;
    private int attemptedProblems;
    private int submissionCount;
    private int penaltyMinutes;
    private int totalScore;
  }

  private static final class ProblemScore {
    private boolean attempted;
    private boolean solved;
    private int wrongBeforeAccepted;
    private int bestScore;
  }
}
