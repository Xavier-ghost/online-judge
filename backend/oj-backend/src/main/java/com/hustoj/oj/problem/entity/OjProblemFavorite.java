package com.hustoj.oj.problem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_problem_favorite")
public class OjProblemFavorite {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long userId;
  private Long problemId;
  private LocalDateTime createdAt;
}
