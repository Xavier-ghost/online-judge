package com.hustoj.oj.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hustoj.oj.submission.entity.OjJudgeJob;
import com.hustoj.oj.submission.entity.OjSubmission;
import com.hustoj.oj.submission.enums.SubmissionStatus;
import com.hustoj.oj.submission.mapper.OjJudgeJobMapper;
import com.hustoj.oj.submission.mapper.OjSubmissionMapper;
import com.hustoj.oj.submission.service.SubmissionQueueService;
import com.hustoj.oj.system.dto.JudgeStatusView;
import com.hustoj.oj.system.entity.OjWorkerHeartbeat;
import com.hustoj.oj.system.mapper.OjWorkerHeartbeatMapper;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class JudgeMonitorService {
  private final OjJudgeJobMapper judgeJobMapper;
  private final OjSubmissionMapper submissionMapper;
  private final OjWorkerHeartbeatMapper heartbeatMapper;
  private final SubmissionQueueService queueService;
  private final StringRedisTemplate redisTemplate;

  public JudgeStatusView status() {
    long pending = judgeJobMapper.selectCount(Wrappers.<OjJudgeJob>lambdaQuery().eq(OjJudgeJob::getStatus, "PENDING"));
    long running = judgeJobMapper.selectCount(Wrappers.<OjJudgeJob>lambdaQuery().eq(OjJudgeJob::getStatus, "RUNNING"));
    long redisExam = redisListSize("oj:judge:queue:exam");
    long redisAssignment = redisListSize("oj:judge:queue:assignment");
    long redisPractice = redisListSize("oj:judge:queue:practice");
    List<JudgeStatusView.WorkerView> workers = heartbeatMapper.selectList(Wrappers.<OjWorkerHeartbeat>lambdaQuery()
            .orderByDesc(OjWorkerHeartbeat::getLastSeenAt))
        .stream()
        .map(item -> new JudgeStatusView.WorkerView(
            item.getWorkerId(),
            item.getWorkerType(),
            item.getHostname(),
            item.getPid(),
            item.getStatus(),
            item.getCurrentJobId(),
            item.getLastSeenAt(),
            item.getLastSeenAt() != null && item.getLastSeenAt().isAfter(LocalDateTime.now().minusSeconds(30)),
            item.getNote()))
        .toList();
    return new JudgeStatusView(
        new JudgeStatusView.QueueView(pending, running, redisExam, redisAssignment, redisPractice),
        workers);
  }

  @Scheduled(fixedDelay = 30000)
  @Transactional
  public void recoverExpiredJobs() {
    LocalDateTime now = LocalDateTime.now();
    List<OjJudgeJob> expired = judgeJobMapper.selectList(Wrappers.<OjJudgeJob>lambdaQuery()
        .eq(OjJudgeJob::getStatus, "RUNNING")
        .lt(OjJudgeJob::getLeaseExpiresAt, now));
    for (OjJudgeJob job : expired) {
      OjSubmission submission = submissionMapper.selectById(job.getSubmissionId());
      if (submission == null) {
        continue;
      }
      submission.setStatus(SubmissionStatus.PENDING.name());
      submission.setScore(0);
      submission.setExecutionTime(null);
      submission.setMemoryUsed(null);
      submission.setCompileErrorMessage(null);
      submission.setRuntimeErrorMessage(null);
      submission.setTestCaseResults("[]");
      submission.setStartedAt(null);
      submission.setFinishedAt(null);
      submission.setWorkerId(null);
      submissionMapper.updateById(submission);

      job.setStatus("PENDING");
      job.setWorkerId(null);
      job.setLeaseExpiresAt(null);
      job.setUpdatedAt(now);
      job.setLastError("Recovered by scheduler");
      judgeJobMapper.updateById(job);
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          queueService.enqueue(job, priorityFrom(job.getPriority()));
        }
      });
    }
  }

  private long redisListSize(String key) {
    Long size = redisTemplate.opsForList().size(key);
    return size == null ? 0L : size;
  }

  private SubmissionQueueService.SubmissionPriority priorityFrom(Integer value) {
    if (value == null) {
      return SubmissionQueueService.SubmissionPriority.PRACTICE;
    }
    return switch (value) {
      case 1 -> SubmissionQueueService.SubmissionPriority.EXAM;
      case 2 -> SubmissionQueueService.SubmissionPriority.ASSIGNMENT;
      default -> SubmissionQueueService.SubmissionPriority.PRACTICE;
    };
  }
}

