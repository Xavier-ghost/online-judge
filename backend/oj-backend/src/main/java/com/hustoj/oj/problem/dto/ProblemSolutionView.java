package com.hustoj.oj.problem.dto;

import com.hustoj.oj.problem.entity.OjProblemSolution;
import java.time.LocalDateTime;
import java.util.List;

public record ProblemSolutionView(
    Long id,
    Long problemId,
    Long contestId,
    Long userId,
    String username,
    String title,
    String contentMd,
    String sourceCode,
    String language,
    Boolean official,
    List<CommentView> comments,
    LocalDateTime createdAt) {
  public record CommentView(
      Long id,
      Long userId,
      String username,
      String contentMd,
      LocalDateTime createdAt) {
  }

  public static ProblemSolutionView of(
      OjProblemSolution solution,
      String username,
      List<CommentView> comments) {
    return new ProblemSolutionView(
        solution.getId(),
        solution.getProblemId(),
        solution.getContestId(),
        solution.getUserId(),
        username,
        solution.getTitle(),
        solution.getContentMd(),
        solution.getSourceCode(),
        solution.getLanguage(),
        solution.getOfficial(),
        comments,
        solution.getCreatedAt());
  }
}

