package com.hustoj.oj.contest.dto;

import java.util.List;

public record ContestRankingView(
    Long contestId,
    String contestCode,
    String title,
    String contestType,
    boolean frozen,
    String freezeAt,
    List<Entry> entries) {
  public record Entry(
      int rank,
      Long userId,
      String username,
      String realName,
      int totalScore,
      int acceptedProblems,
      int attemptedProblems,
      int submissionCount,
      int penaltyMinutes,
      double acceptanceRate) {
  }
}
