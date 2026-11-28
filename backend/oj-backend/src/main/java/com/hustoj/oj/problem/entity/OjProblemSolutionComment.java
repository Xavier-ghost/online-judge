package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_problem_solution_comment")
public class OjProblemSolutionComment {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long solutionId;
  private Long userId;
  private String contentMd;
  private LocalDateTime createdAt;
}

