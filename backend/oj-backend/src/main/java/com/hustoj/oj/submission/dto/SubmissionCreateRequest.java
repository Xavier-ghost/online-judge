package com.hustoj.oj.submission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubmissionCreateRequest(
    Long contestId,
    @NotNull Long problemId,
    @NotBlank String language,
    @NotBlank String code) {
}
