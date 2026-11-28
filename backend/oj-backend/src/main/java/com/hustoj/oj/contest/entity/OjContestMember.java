package com.hustoj.oj.contest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("oj_contest_member")
public class OjContestMember {
  @TableId(type = IdType.AUTO)
  private Long id;
  private Long contestId;
  private Long userId;
  private String memberRole;
  private LocalDateTime joinedAt;
  private String status;
}

