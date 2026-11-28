package com.hustoj.oj.submission.dto;

import com.hustoj.oj.submission.entity.OjSubmission;
import com.hustoj.oj.submission.entity.OjSubmissionCase;
import java.time.LocalDateTime;
import java.util.List;

public record SubmissionView(
    Long id,
    String submissionNo,
    Long contestId,
    Long problemId,
    String problemTitle,
    Long userId,
    String username,
    String language,
    String status,
    String verdict,
    Integer score,
    Integer executionTime,
    Integer memoryUsed,
    String compileErrorMessage,
    String runtimeErrorMessage,
    String code,
    List<TestCaseResultView> testCaseResults,
    LocalDateTime submittedAt,
    LocalDateTime startedAt,
    LocalDateTime finishedAt) {
  public static SubmissionView from(
      OjSubmission item,
      String problemTitle,
      String username,
      List<TestCaseResultView> results,
      boolean includeCode) {
    return new SubmissionView(
        item.getId(),
        item.getSubmissionNo(),
        item.getContestId(),
        item.getProblemId(),
        problemTitle,
        item.getUserId(),
        username,
        item.getLanguage(),
        item.getStatus(),
        item.getStatus(),
        item.getScore(),
        item.getExecutionTime(),
        item.getMemoryUsed(),
        item.getCompileErrorMessage(),
        item.getRuntimeErrorMessage(),
        includeCode ? item.getCode() : null,
        results,
        item.getSubmittedAt(),
        item.getStartedAt(),
        item.getFinishedAt());
  }

  public record TestCaseResultView(
      Integer caseOrder,
      String status,
      Integer executionTime,
      Integer memoryUsed,
      String input,
      String expectedOutput,
      String actualOutput,
      Boolean hidden,
      String message) {
  }

  public static TestCaseResultView fromCase(OjSubmissionCase item, boolean hidden, String input) {
    return new TestCaseResultView(
        item.getCaseOrder(),
        item.getVerdict(),
        item.getTimeCostMs(),
        item.getMemoryCostKb(),
        hidden ? null : input,
        hidden ? null : item.getExpectedOutput(),
        hidden ? null : item.getActualOutput(),
        hidden,
        item.getMessage());
  }
}
