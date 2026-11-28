package com.hustoj.oj.contest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("oj_contest_problem")
public class OjContestProblem {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long contestId;
  private Long problemId;
  private Integer score;
  private Integer sortOrder;
}

