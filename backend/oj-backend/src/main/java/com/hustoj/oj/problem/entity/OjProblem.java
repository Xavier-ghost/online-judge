package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_problem")
public class OjProblem {
  @TableId(type = IdType.AUTO)
  private Long id;
  private String problemCode;
  private String title;
  private String sourceType;
  private String difficulty;
  private Integer timeLimitMs;
  private Integer memoryLimitMb;
  private BigDecimal cpuQuota;
  private String descriptionMd;
  private String inputDesc;
  private String outputDesc;
  private String hintMd;
  private String tagsJson;
  private Long authorId;
  private Boolean visible;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}

