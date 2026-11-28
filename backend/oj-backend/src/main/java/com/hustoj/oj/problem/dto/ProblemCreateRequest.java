package com.hustoj.oj.problem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ProblemCreateRequest(
    String problemCode,
    @NotBlank String title,
    String sourceType,
    String difficulty,
    Integer timeLimitMs,
    Integer memoryLimitMb,
    String descriptionMd,
    String inputDesc,
    String outputDesc,
    String hintMd,
    Boolean visible,
    List<String> tags,
    List<CaseRequest> samples,
    @NotEmpty List<CaseRequest> testcases) {
  public record CaseRequest(
      String input,
      String output,
      Boolean hidden) {
  }
}
