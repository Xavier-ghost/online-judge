package com.hustoj.oj.contest.dto;

import com.hustoj.oj.contest.entity.OjContest;
import java.time.LocalDateTime;
import java.util.List;

public record ContestView(
    Long id,
    String contestCode,
    String title,
    String descriptionMd,
    LocalDateTime startTime,
    LocalDateTime endTime,
    LocalDateTime freezeAt,
    String contestType,
    String status,
    Long createdBy,
    long memberCount,
    boolean joined,
    boolean frozen,
    List<ContestProblemView> problems,
    LocalDateTime createdAt) {
  public record ContestProblemView(
      Long problemId,
      String problemCode,
      String title,
      Integer score,
      Integer sortOrder) {
  }

  public static ContestView of(
      OjContest contest,
      long memberCount,
      boolean joined,
      boolean frozen,
      List<ContestProblemView> problems) {
    return new ContestView(
        contest.getId(),
        contest.getContestCode(),
        contest.getTitle(),
        contest.getDescriptionMd(),
        contest.getStartTime(),
        contest.getEndTime(),
        contest.getFreezeAt(),
        contest.getContestType(),
        contest.getStatus(),
        contest.getCreatedBy(),
        memberCount,
        joined,
        frozen,
        problems,
        contest.getCreatedAt());
  }
}
