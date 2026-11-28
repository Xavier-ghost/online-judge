package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("oj_problem_sample")
public class OjProblemSample {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long problemId;
  private Integer sampleOrder;
  private String inputText;
  private String outputText;
}

