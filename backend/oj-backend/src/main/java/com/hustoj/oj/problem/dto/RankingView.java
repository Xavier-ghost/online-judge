package com.hustoj.oj.problem.dto;

import java.util.List;

public record RankingView(
    String range,
    List<Entry> entries) {
  public record Entry(
      int rank,
      Long userId,
      String username,
      String realName,
      long acceptedProblems,
      long attemptedProblems,
      long submissionCount,
      double acceptanceRate) {
  }
}
