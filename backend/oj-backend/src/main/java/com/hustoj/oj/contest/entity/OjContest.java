package com.hustoj.oj.contest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_contest")
public class OjContest {
  @TableId(type = IdType.AUTO)
  private Long id;
  private String contestCode;
  private String title;
  private String descriptionMd;
  private LocalDateTime startTime;
  private LocalDateTime endTime;
  private LocalDateTime freezeAt;
  private String contestType;
  private String status;
  private Long createdBy;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}
