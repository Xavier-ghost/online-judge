package com.hustoj.oj.system.dto;

import java.time.LocalDateTime;
import java.util.List;

public record JudgeStatusView(
    QueueView queue,
    List<WorkerView> workers) {
  public record QueueView(
      long pending,
      long running,
      long redisExam,
      long redisAssignment,
      long redisPractice) {
  }

  public record WorkerView(
      String workerId,
      String workerType,
      String hostname,
      Integer pid,
      String status,
      Long currentJobId,
      LocalDateTime lastSeenAt,
      boolean online,
      String note) {
  }
}
