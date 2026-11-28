package com.hustoj.oj.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank String username,
    @NotBlank @Size(min = 6, max = 128) String password,
    String realName,
    String studentNo,
    String email) {
}

