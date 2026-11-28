package com.hustoj.oj.submission.service;

import com.hustoj.oj.submission.entity.OjJudgeJob;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SubmissionQueueService {
  private static final String QUEUE_EXAM = "oj:judge:queue:exam";
  private static final String QUEUE_ASSIGNMENT = "oj:judge:queue:assignment";
  private static final String QUEUE_PRACTICE = "oj:judge:queue:practice";

  private final StringRedisTemplate redisTemplate;

  public void enqueue(OjJudgeJob job, SubmissionPriority priority) {
    String queueKey = queueKey(priority);
    redisTemplate.opsForList().rightPush(queueKey, String.valueOf(job.getSubmissionId()));
    redisTemplate.expire(queueKey, Duration.ofDays(1));
  }

  public String[] queueKeysByPriority() {
    return new String[] {QUEUE_EXAM, QUEUE_ASSIGNMENT, QUEUE_PRACTICE};
  }

  public static String queueKey(SubmissionPriority priority) {
    return switch (priority) {
      case EXAM -> QUEUE_EXAM;
      case ASSIGNMENT -> QUEUE_ASSIGNMENT;
      case PRACTICE -> QUEUE_PRACTICE;
    };
  }

  public enum SubmissionPriority {
    EXAM,
    ASSIGNMENT,
    PRACTICE
  }
}
