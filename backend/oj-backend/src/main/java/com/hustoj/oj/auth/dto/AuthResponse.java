package com.hustoj.oj.auth.dto;

import com.hustoj.oj.user.dto.UserView;

public record AuthResponse(String token, UserView user) {
}

