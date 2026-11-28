package com.hustoj.oj.problem.dto;

import jakarta.validation.constraints.NotBlank;

public record ProblemSolutionCreateRequest(
    @NotBlank String title,
    @NotBlank String contentMd,
    String sourceCode,
    String language,
    Boolean official,
    Long contestId) {
}

