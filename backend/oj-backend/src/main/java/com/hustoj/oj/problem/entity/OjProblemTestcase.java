package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("oj_problem_testcase")
public class OjProblemTestcase {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long problemId;
  private Integer caseOrder;
  private String inputText;
  private String outputText;
  @TableField("is_hidden")
  private Boolean hidden;
}

