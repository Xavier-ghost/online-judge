package com.hustoj.oj.problem.dto;

import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.entity.OjProblemSample;
import com.hustoj.oj.problem.entity.OjProblemTestcase;
import java.time.LocalDateTime;
import java.util.List;

public record ProblemView(
    Long id,
    String problemCode,
    String title,
    String sourceType,
    String difficulty,
    Integer timeLimitMs,
    Integer memoryLimitMb,
    String descriptionMd,
    String inputDesc,
    String outputDesc,
    String hintMd,
    List<String> tags,
    Boolean visible,
    Boolean favorite,
    String solveStatus,
    Integer submissionCount,
    Integer acceptedCount,
    List<CaseView> samples,
    List<CaseView> testcases,
    LocalDateTime createdAt) {
  public static ProblemView from(
      OjProblem problem,
      List<OjProblemSample> samples,
      List<OjProblemTestcase> testcases,
      List<String> tags,
      boolean includeHidden,
      boolean favorite,
      String solveStatus,
      int submissionCount,
      int acceptedCount) {
    return new ProblemView(
        problem.getId(),
        problem.getProblemCode(),
        problem.getTitle(),
        problem.getSourceType(),
        problem.getDifficulty(),
        problem.getTimeLimitMs(),
        problem.getMemoryLimitMb(),
        problem.getDescriptionMd(),
        problem.getInputDesc(),
        problem.getOutputDesc(),
        problem.getHintMd(),
        tags,
        problem.getVisible(),
        favorite,
        solveStatus,
        submissionCount,
        acceptedCount,
        samples.stream().map(item -> new CaseView(item.getSampleOrder(), item.getInputText(), item.getOutputText(), false)).toList(),
        testcases.stream().map(item -> new CaseView(item.getCaseOrder(), includeHidden ? item.getInputText() : null, includeHidden ? item.getOutputText() : null, item.getHidden())).toList(),
        problem.getCreatedAt());
  }

  public record CaseView(Integer order, String input, String output, Boolean hidden) {
  }
}
