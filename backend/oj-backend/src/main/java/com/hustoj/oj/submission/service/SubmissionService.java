package com.hustoj.oj.submission.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustoj.oj.common.exception.BusinessException;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.mapper.OjProblemMapper;
import com.hustoj.oj.contest.entity.OjContest;
import com.hustoj.oj.contest.entity.OjContestMember;
import com.hustoj.oj.contest.entity.OjContestProblem;
import com.hustoj.oj.contest.mapper.OjContestMapper;
import com.hustoj.oj.contest.mapper.OjContestMemberMapper;
import com.hustoj.oj.contest.mapper.OjContestProblemMapper;
import com.hustoj.oj.submission.dto.SubmissionCreateRequest;
import com.hustoj.oj.submission.dto.SubmissionView;
import com.hustoj.oj.submission.dto.SubmissionView.TestCaseResultView;
import com.hustoj.oj.submission.entity.OjJudgeJob;
import com.hustoj.oj.submission.entity.OjSubmission;
import com.hustoj.oj.submission.enums.SubmissionStatus;
import com.hustoj.oj.submission.mapper.OjJudgeJobMapper;
import com.hustoj.oj.submission.mapper.OjSubmissionMapper;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SubmissionService {
  private final OjSubmissionMapper submissionMapper;
  private final OjJudgeJobMapper judgeJobMapper;
  private final OjProblemMapper problemMapper;
  private final OjContestMapper contestMapper;
  private final OjContestMemberMapper contestMemberMapper;
  private final OjContestProblemMapper contestProblemMapper;
  private final SysUserMapper userMapper;
  private final SubmissionQueueService queueService;
  private final SubmissionRateLimiter rateLimiter;
  private final ObjectMapper objectMapper;

  @Transactional
  public SubmissionView submit(UserPrincipal principal, SubmissionCreateRequest request, String clientIp) {
    rateLimiter.check(principal.id());

    OjProblem problem = problemMapper.selectById(request.problemId());
    if (problem == null || !Boolean.TRUE.equals(problem.getVisible())) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    Long contestId = request.contestId();
    if (contestId != null) {
      OjContest contest = contestMapper.selectById(contestId);
      if (contest == null) {
        throw new BusinessException(HttpStatus.NOT_FOUND, "竞赛不存在");
      }
      if (!List.of("PUBLISHED", "RUNNING").contains(contest.getStatus())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "当前竞赛尚未开放提交");
      }
      if (contest.getStartTime() != null && LocalDateTime.now().isBefore(contest.getStartTime())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "竞赛尚未开始");
      }
      if (contest.getEndTime() != null && LocalDateTime.now().isAfter(contest.getEndTime())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "竞赛已经结束");
      }
      if (contestMemberMapper.selectCount(Wrappers.<OjContestMember>lambdaQuery()
          .eq(OjContestMember::getContestId, contestId)
          .eq(OjContestMember::getUserId, principal.id())) == 0) {
        throw new BusinessException(HttpStatus.FORBIDDEN, "请先报名竞赛");
      }
      boolean contestContainsProblem = contestProblemMapper.selectCount(Wrappers.<OjContestProblem>lambdaQuery()
          .eq(OjContestProblem::getContestId, contestId)
          .eq(OjContestProblem::getProblemId, request.problemId())) > 0;
      if (!contestContainsProblem) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "该题目未绑定到当前竞赛");
      }
    }

    String language = request.language().trim().toLowerCase(Locale.ROOT);
    if (!List.of("cpp", "java", "python").contains(language)) {
      throw new BusinessException("当前仅支持 C++17、Java 17 和 Python 3");
    }

    if (request.code().getBytes(StandardCharsets.UTF_8).length > 256 * 1024) {
      throw new BusinessException("当前代码过长，超过 256KB");
    }

    LocalDateTime now = LocalDateTime.now();
    OjSubmission submission = new OjSubmission();
    submission.setSubmissionNo(buildSubmissionNo());
    submission.setContestId(contestId);
    submission.setProblemId(request.problemId());
    submission.setUserId(principal.id());
    submission.setLanguage(language);
    submission.setCode(request.code());
    submission.setSourceHash(sha256(request.code()));
    submission.setStatus(SubmissionStatus.PENDING.name());
    submission.setScore(0);
    submission.setExecutionTime(null);
    submission.setMemoryUsed(null);
    submission.setCompileErrorMessage(null);
    submission.setRuntimeErrorMessage(null);
    submission.setTestCaseResults("[]");
    submission.setJudgeAttempts(0);
    submission.setSubmittedAt(now);
    submission.setClientIp(clientIp == null ? "" : clientIp);
    submissionMapper.insert(submission);

    OjJudgeJob job = new OjJudgeJob();
    job.setSubmissionId(submission.getId());
    job.setStatus("PENDING");
    job.setPriority(contestId != null ? 1 : 3);
    job.setRetryCount(0);
    job.setLastError("");
    job.setCreatedAt(now);
    job.setUpdatedAt(now);
    judgeJobMapper.insert(job);

    final OjJudgeJob queuedJob = job;
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        queueService.enqueue(queuedJob, contestId != null ? SubmissionQueueService.SubmissionPriority.EXAM : SubmissionQueueService.SubmissionPriority.PRACTICE);
      }
    });
    return detail(submission.getId(), principal, false);
  }

  public List<SubmissionView> list(UserPrincipal principal) {
    return submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery()
            .eq(OjSubmission::getUserId, principal.id())
            .orderByDesc(OjSubmission::getSubmittedAt))
        .stream()
        .map(item -> toView(item, List.of(), false))
        .toList();
  }

  public SubmissionView detail(Long id, UserPrincipal principal, boolean includeCode) {
    OjSubmission submission = submissionMapper.selectById(id);
    if (submission == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "提交不存在");
    }
    if (!submission.getUserId().equals(principal.id())) {
      throw new BusinessException(HttpStatus.FORBIDDEN, "不能查看他人的提交");
    }

    List<TestCaseResultView> results = parseResults(submission.getTestCaseResults());
    return toView(submission, results, includeCode);
  }

  private SubmissionView toView(OjSubmission item, List<TestCaseResultView> results, boolean includeCode) {
    SysUser user = userMapper.selectById(item.getUserId());
    OjProblem problem = problemMapper.selectById(item.getProblemId());
    return SubmissionView.from(
        item,
        problem == null ? "" : problem.getTitle(),
        user == null ? "" : user.getUsername(),
        results,
        includeCode);
  }

  private List<TestCaseResultView> parseResults(String json) {
    if (!StringUtils.hasText(json)) {
      return List.of();
    }
    try {
      List<TestCaseResultView> results = objectMapper.readValue(
          json,
          new TypeReference<List<TestCaseResultView>>() {});
      return results.stream()
          .sorted(Comparator.comparingInt(result -> result.caseOrder() == null ? 0 : result.caseOrder()))
          .toList();
    } catch (Exception error) {
      return List.of();
    }
  }

  private static String buildSubmissionNo() {
    return "S" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 9999);
  }

  private static String sha256(String text) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception error) {
      throw new IllegalStateException(error);
    }
  }
}
