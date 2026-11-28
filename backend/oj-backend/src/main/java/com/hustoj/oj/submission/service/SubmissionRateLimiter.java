package com.hustoj.oj.submission.service;

import com.hustoj.oj.common.exception.BusinessException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SubmissionRateLimiter {
  private static final int MAX_PER_MINUTE = 10;

  private final StringRedisTemplate redisTemplate;

  public void check(Long userId) {
    String key = "oj:rate:submit:" + userId + ":" + (System.currentTimeMillis() / 60000);
    Long count = redisTemplate.opsForValue().increment(key);
    if (count != null && count == 1L) {
      redisTemplate.expire(key, Duration.ofMinutes(2));
    }
    if (count != null && count > MAX_PER_MINUTE) {
      throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "每分钟最多提交 10 次");
    }
  }
}
