package com.hustoj.oj.submission.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_judge_job")
public class OjJudgeJob {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long submissionId;
  private String status;
  private Integer priority;
  private String workerId;
  private LocalDateTime leaseExpiresAt;
  private Integer retryCount;
  private String lastError;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
  private LocalDateTime startedAt;
  private LocalDateTime finishedAt;
}

