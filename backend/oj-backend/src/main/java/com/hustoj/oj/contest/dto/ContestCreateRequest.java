package com.hustoj.oj.contest.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;

public record ContestCreateRequest(
    String contestCode,
    @NotBlank String title,
    String descriptionMd,
    LocalDateTime startTime,
    LocalDateTime endTime,
    LocalDateTime freezeAt,
    String contestType,
    String status,
    List<Long> problemIds,
    List<ContestProblemRequest> problems) {
  public record ContestProblemRequest(Long problemId, Integer score, Integer sortOrder) {
  }
}
