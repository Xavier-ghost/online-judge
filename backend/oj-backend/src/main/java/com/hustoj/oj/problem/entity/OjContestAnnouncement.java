package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_contest_announcement")
public class OjContestAnnouncement {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long contestId;
  private String title;
  private String contentMd;
  private Boolean pinned;
  private Boolean visible;
  private Long publishedBy;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}

