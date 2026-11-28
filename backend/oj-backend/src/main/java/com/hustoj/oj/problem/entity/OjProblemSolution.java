package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_problem_solution")
public class OjProblemSolution {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long problemId;
  private Long contestId;
  private Long userId;
  private String title;
  private String contentMd;
  private String sourceCode;
  private String language;
  private Boolean official;
  private Boolean visible;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}

