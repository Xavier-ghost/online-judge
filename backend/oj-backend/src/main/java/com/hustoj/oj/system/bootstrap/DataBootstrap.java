package com.hustoj.oj.system.bootstrap;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.entity.OjProblemSample;
import com.hustoj.oj.problem.entity.OjProblemTestcase;
import com.hustoj.oj.problem.mapper.OjProblemMapper;
import com.hustoj.oj.problem.mapper.OjProblemSampleMapper;
import com.hustoj.oj.problem.mapper.OjProblemTestcaseMapper;
import com.hustoj.oj.contest.entity.OjContest;
import com.hustoj.oj.contest.entity.OjContestProblem;
import com.hustoj.oj.contest.mapper.OjContestMapper;
import com.hustoj.oj.contest.mapper.OjContestProblemMapper;
import com.hustoj.oj.problem.entity.OjContestAnnouncement;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import com.hustoj.oj.problem.entity.OjProblemSolution;
import com.hustoj.oj.problem.mapper.OjContestAnnouncementMapper;
import com.hustoj.oj.problem.mapper.OjProblemSolutionMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataBootstrap implements CommandLineRunner {
  private final SysUserMapper userMapper;
  private final OjProblemMapper problemMapper;
  private final OjProblemSampleMapper sampleMapper;
  private final OjProblemTestcaseMapper testcaseMapper;
  private final OjContestMapper contestMapper;
  private final OjContestProblemMapper contestProblemMapper;
  private final OjProblemSolutionMapper solutionMapper;
  private final OjContestAnnouncementMapper announcementMapper;
  private final PasswordEncoder passwordEncoder;

  @Value("${oj.bootstrap.admin-username}")
  private String adminUsername;

  @Value("${oj.bootstrap.admin-password}")
  private String adminPassword;

  @Value("${oj.bootstrap.admin-real-name}")
  private String adminRealName;

  @Override
  @Transactional
  public void run(String... args) {
    ensureAdmin();
    ensureSeedProblem();
    ensureSeedContest();
    ensureSeedDiscussion();
  }

  private void ensureAdmin() {
    SysUser existed = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getUsername, adminUsername));
    if (existed != null) {
      return;
    }
    LocalDateTime now = LocalDateTime.now();
    SysUser user = new SysUser();
    user.setUsername(adminUsername);
    user.setPasswordHash(passwordEncoder.encode(adminPassword));
    user.setRealName(adminRealName);
    user.setStudentNo("");
    user.setEmail("");
    user.setPhone("");
    user.setAvatarUrl("");
    user.setRole("ADMIN");
    user.setStatus("ACTIVE");
    user.setCreatedAt(now);
    user.setUpdatedAt(now);
    userMapper.insert(user);
  }

  private void ensureSeedProblem() {
    OjProblem existed = problemMapper.selectOne(Wrappers.<OjProblem>lambdaQuery()
        .eq(OjProblem::getProblemCode, "A_PLUS_B"));
    if (existed != null) {
      return;
    }
    LocalDateTime now = LocalDateTime.now();
    OjProblem problem = new OjProblem();
    problem.setProblemCode("A_PLUS_B");
    problem.setTitle("A + B Problem");
    problem.setSourceType("PUBLIC");
    problem.setDifficulty("BEGINNER");
    problem.setTimeLimitMs(1000);
    problem.setMemoryLimitMb(256);
    problem.setCpuQuota(BigDecimal.ONE);
    problem.setDescriptionMd("输入两个整数 a 和 b，输出它们的和。");
    problem.setInputDesc("一行包含两个整数 a 和 b。");
    problem.setOutputDesc("输出一个整数，表示 a + b。");
    problem.setHintMd("");
    problem.setTagsJson("[\"数组\",\"基础\"]");
    problem.setVisible(true);
    problem.setCreatedAt(now);
    problem.setUpdatedAt(now);
    problemMapper.insert(problem);

    OjProblemSample sample = new OjProblemSample();
    sample.setProblemId(problem.getId());
    sample.setSampleOrder(1);
    sample.setInputText("1 2\n");
    sample.setOutputText("3\n");
    sampleMapper.insert(sample);

    insertCase(problem.getId(), 1, "1 2\n", "3\n");
    insertCase(problem.getId(), 2, "-8 13\n", "5\n");
    insertCase(problem.getId(), 3, "0 0\n", "0\n");
  }

  private void insertCase(Long problemId, int order, String input, String output) {
    OjProblemTestcase testcase = new OjProblemTestcase();
    testcase.setProblemId(problemId);
    testcase.setCaseOrder(order);
    testcase.setInputText(input);
    testcase.setOutputText(output);
    testcase.setHidden(true);
    testcaseMapper.insert(testcase);
  }

  private void ensureSeedContest() {
    OjContest existed = contestMapper.selectOne(Wrappers.<OjContest>lambdaQuery()
        .eq(OjContest::getContestCode, "TRAINING_2026_01"));
    if (existed != null) {
      return;
    }
    List<OjProblem> problems = problemMapper.selectList(Wrappers.<OjProblem>lambdaQuery()
        .eq(OjProblem::getVisible, true)
        .orderByAsc(OjProblem::getCreatedAt));
    if (problems.isEmpty()) {
      return;
    }
    SysUser admin = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getUsername, adminUsername));
    if (admin == null) {
      return;
    }
    LocalDateTime now = LocalDateTime.now();
    OjContest contest = new OjContest();
    contest.setContestCode("TRAINING_2026_01");
    contest.setTitle("2026 训练赛");
    contest.setDescriptionMd("这是一个默认训练赛，用于验证竞赛模块。");
    contest.setStartTime(now.minusDays(1));
    contest.setEndTime(now.plusDays(30));
    contest.setFreezeAt(now.plusDays(30).minusHours(1));
    contest.setContestType("ACM");
    contest.setStatus("PUBLISHED");
    contest.setCreatedBy(admin.getId());
    contest.setCreatedAt(now);
    contest.setUpdatedAt(now);
    contestMapper.insert(contest);

    for (int i = 0; i < Math.min(3, problems.size()); i++) {
      OjContestProblem bind = new OjContestProblem();
      bind.setContestId(contest.getId());
      bind.setProblemId(problems.get(i).getId());
      bind.setScore(100);
      bind.setSortOrder(i + 1);
      contestProblemMapper.insert(bind);
    }
  }

  private void ensureSeedDiscussion() {
    OjProblem problem = problemMapper.selectOne(Wrappers.<OjProblem>lambdaQuery()
        .eq(OjProblem::getProblemCode, "A_PLUS_B"));
    SysUser admin = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getUsername, adminUsername));
    OjContest contest = contestMapper.selectOne(Wrappers.<OjContest>lambdaQuery()
        .eq(OjContest::getContestCode, "TRAINING_2026_01"));
    if (problem == null || admin == null) {
      return;
    }

    if (solutionMapper.selectCount(Wrappers.<OjProblemSolution>lambdaQuery()
        .eq(OjProblemSolution::getProblemId, problem.getId())
        .eq(OjProblemSolution::getOfficial, true)) == 0) {
      OjProblemSolution solution = new OjProblemSolution();
      solution.setProblemId(problem.getId());
      solution.setContestId(contest == null ? null : contest.getId());
      solution.setUserId(admin.getId());
      solution.setTitle("A + B 官方题解");
      solution.setContentMd("直接读取两个整数并输出它们的和即可。注意关闭同步提升读写效率。");
      solution.setSourceCode("#include <bits/stdc++.h>\nusing namespace std;\nint main(){ long long a,b; cin>>a>>b; cout<<a+b<<\"\\n\"; }\n");
      solution.setLanguage("cpp");
      solution.setOfficial(true);
      solution.setVisible(true);
      solution.setCreatedAt(LocalDateTime.now());
      solution.setUpdatedAt(LocalDateTime.now());
      solutionMapper.insert(solution);
    }

    if (contest != null && announcementMapper.selectCount(Wrappers.<OjContestAnnouncement>lambdaQuery()
        .eq(OjContestAnnouncement::getContestId, contest.getId())) == 0) {
      OjContestAnnouncement announcement = new OjContestAnnouncement();
      announcement.setContestId(contest.getId());
      announcement.setTitle("训练赛说明");
      announcement.setContentMd("这是一场默认训练赛，用于验证竞赛、封榜、题解和公告链路。");
      announcement.setPinned(true);
      announcement.setVisible(true);
      announcement.setPublishedBy(admin.getId());
      announcement.setCreatedAt(LocalDateTime.now());
      announcement.setUpdatedAt(LocalDateTime.now());
      announcementMapper.insert(announcement);
    }
  }
}
