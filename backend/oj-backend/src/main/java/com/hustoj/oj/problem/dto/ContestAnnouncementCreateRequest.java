package com.hustoj.oj.problem.dto;

import jakarta.validation.constraints.NotBlank;

public record ContestAnnouncementCreateRequest(
    @NotBlank String title,
    @NotBlank String contentMd,
    Boolean pinned) {
}

