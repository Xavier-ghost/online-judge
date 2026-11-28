package com.hustoj.oj.submission.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_submission")
public class OjSubmission {
  @TableId(type = IdType.AUTO)
  private Long id;
  private String submissionNo;
  private Long contestId;
  private Long problemId;
  private Long userId;
  private String language;
  private String code;
  private String sourceHash;
  private String status;
  private Integer score;
  private Integer executionTime;
  private Integer memoryUsed;
  private String compileErrorMessage;
  private String runtimeErrorMessage;
  private String testCaseResults;
  private Integer judgeAttempts;
  private LocalDateTime submittedAt;
  private LocalDateTime startedAt;
  private LocalDateTime finishedAt;
  private String workerId;
  private String clientIp;
}

