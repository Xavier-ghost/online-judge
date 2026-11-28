package com.hustoj.oj.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_worker_heartbeat")
public class OjWorkerHeartbeat {
  @TableId(type = IdType.AUTO)
  private Long id;
  private String workerId;
  private String workerType;
  private String hostname;
  private Integer pid;
  private String status;
  private Long currentJobId;
  private LocalDateTime currentJobStartedAt;
  private String note;
  private LocalDateTime lastSeenAt;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}

