package com.hustoj.oj.submission.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("oj_submission_case")
public class OjSubmissionCase {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long submissionId;
  private Integer caseOrder;
  private String verdict;
  private String expectedOutput;
  private String actualOutput;
  private Integer timeCostMs;
  private Integer memoryCostKb;
  private String message;
}

