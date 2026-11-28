package com.hustoj.oj.problem.dto;

import jakarta.validation.constraints.NotBlank;

public record ProblemSolutionCommentRequest(
    @NotBlank String contentMd) {
}

