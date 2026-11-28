package com.hustoj.oj.problem.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustoj.oj.common.exception.BusinessException;
import com.hustoj.oj.common.security.SecurityUtils;
import com.hustoj.oj.common.security.UserPrincipal;
import com.hustoj.oj.problem.dto.ProblemCreateRequest;
import com.hustoj.oj.problem.dto.ProblemStatisticsView;
import com.hustoj.oj.problem.dto.ProblemView;
import com.hustoj.oj.problem.dto.RankingView;
import com.hustoj.oj.problem.entity.OjProblem;
import com.hustoj.oj.problem.entity.OjProblemFavorite;
import com.hustoj.oj.problem.entity.OjProblemSample;
import com.hustoj.oj.problem.entity.OjProblemTestcase;
import com.hustoj.oj.problem.mapper.OjProblemFavoriteMapper;
import com.hustoj.oj.problem.mapper.OjProblemMapper;
import com.hustoj.oj.problem.mapper.OjProblemSampleMapper;
import com.hustoj.oj.problem.mapper.OjProblemTestcaseMapper;
import com.hustoj.oj.submission.entity.OjSubmission;
import com.hustoj.oj.submission.mapper.OjSubmissionMapper;
import com.hustoj.oj.user.entity.SysUser;
import com.hustoj.oj.user.mapper.SysUserMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProblemService {
  private final OjProblemMapper problemMapper;
  private final OjProblemSampleMapper sampleMapper;
  private final OjProblemTestcaseMapper testcaseMapper;
  private final OjProblemFavoriteMapper favoriteMapper;
  private final OjSubmissionMapper submissionMapper;
  private final SysUserMapper userMapper;
  private final ObjectMapper objectMapper;

  public List<ProblemView> listPublicProblems(String keyword, String difficulty, String tag, String solveStatus, Boolean favoritesOnly, String sort, UserPrincipal principal) {
    return buildList(
        problemMapper.selectList(Wrappers.<OjProblem>lambdaQuery()
            .eq(OjProblem::getVisible, true)
            .orderByDesc(OjProblem::getCreatedAt)),
        principal,
        keyword,
        difficulty,
        tag,
        solveStatus,
        favoritesOnly,
        sort,
        false);
  }

  public List<ProblemView> listAdminProblems(String keyword, String difficulty, String tag, Boolean visible, String sort, UserPrincipal principal) {
    List<ProblemView> result = buildList(
        problemMapper.selectList(Wrappers.<OjProblem>lambdaQuery()
            .eq(visible != null, OjProblem::getVisible, visible)
            .orderByDesc(OjProblem::getCreatedAt)),
        principal,
        keyword,
        difficulty,
        tag,
        null,
        false,
        sort,
        true);
    return result;
  }

  public ProblemView getProblem(Long id, UserPrincipal principal) {
    OjProblem problem = problemMapper.selectById(id);
    if (problem == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    if (!Boolean.TRUE.equals(problem.getVisible()) && !SecurityUtils.isAdmin(principal)) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    Map<Long, ProblemContext> contextMap = buildProblemContext(List.of(problem), principal);
    return toView(problem, SecurityUtils.isAdmin(principal), contextMap.getOrDefault(problem.getId(), ProblemContext.empty()));
  }

  @Transactional
  public ProblemView createProblem(UserPrincipal principal, ProblemCreateRequest request) {
    String problemCode = normalizedCode(request.problemCode(), request.title());
    if (problemMapper.selectOne(Wrappers.<OjProblem>lambdaQuery().eq(OjProblem::getProblemCode, problemCode)) != null) {
      throw new BusinessException(HttpStatus.CONFLICT, "题号已存在");
    }
    OjProblem problem = new OjProblem();
    fillProblem(problem, request, principal.id());
    problem.setProblemCode(problemCode);
    problemMapper.insert(problem);
    replaceSamples(problem.getId(), request.samples());
    replaceTestcases(problem.getId(), request.testcases());
    return getProblem(problem.getId(), principal);
  }

  @Transactional
  public ProblemView updateProblem(Long id, UserPrincipal principal, ProblemCreateRequest request) {
    OjProblem problem = problemMapper.selectById(id);
    if (problem == null) {
      throw new BusinessException(HttpStatus.NOT_FOUND, "题目不存在");
    }
    fillProblem(problem, request, problem.getAuthorId());
    problemMapper.updateById(problem);
    replaceSamples(problem.getId(), request.samples());
    replaceTestcases(problem.getId(), request.testcases());
    return getProblem(problem.getId(), principal);
  }

  @Transactional
  public void deleteProblem(Long id) {
    favoriteMapper.delete(Wrappers.<OjProblemFavorite>lambdaQuery().eq(OjProblemFavorite::getProblemId, id));
    sampleMapper.delete(Wrappers.<OjProblemSample>lambdaQuery().eq(OjProblemSample::getProblemId, id));
    testcaseMapper.delete(Wrappers.<OjProblemTestcase>lambdaQuery().eq(OjProblemTestcase::getProblemId, id));
    problemMapper.deleteById(id);
  }

  public List<ProblemCreateRequest> exportProblems() {
    return problemMapper.selectList(Wrappers.<OjProblem>lambdaQuery()
            .orderByDesc(OjProblem::getCreatedAt))
        .stream()
        .map(problem -> {
          List<OjProblemSample> samples = sampleMapper.selectList(Wrappers.<OjProblemSample>lambdaQuery()
              .eq(OjProblemSample::getProblemId, problem.getId())
              .orderByAsc(OjProblemSample::getSampleOrder));
          List<OjProblemTestcase> testcases = testcaseMapper.selectList(Wrappers.<OjProblemTestcase>lambdaQuery()
              .eq(OjProblemTestcase::getProblemId, problem.getId())
              .orderByAsc(OjProblemTestcase::getCaseOrder));
          return new ProblemCreateRequest(
              problem.getProblemCode(),
              problem.getTitle(),
              problem.getSourceType(),
              problem.getDifficulty(),
              problem.getTimeLimitMs(),
              problem.getMemoryLimitMb(),
              problem.getDescriptionMd(),
              problem.getInputDesc(),
              problem.getOutputDesc(),
              problem.getHintMd(),
              problem.getVisible(),
              parseTags(problem.getTagsJson()),
              samples.stream().map(item -> new ProblemCreateRequest.CaseRequest(item.getInputText(), item.getOutputText(), false)).toList(),
              testcases.stream().map(item -> new ProblemCreateRequest.CaseRequest(item.getInputText(), item.getOutputText(), item.getHidden())).toList());
        })
        .toList();
  }

  @Transactional
  public List<ProblemView> importProblems(String payload, Long authorId) {
    List<ProblemCreateRequest> items = parseImportPayload(payload);
    List<ProblemView> imported = new ArrayList<>();
    UserPrincipal admin = new UserPrincipal(authorId, "", "ADMIN", "");
    for (ProblemCreateRequest request : items) {
      String problemCode = normalizedCode(request.problemCode(), request.title());
      OjProblem existed = problemMapper.selectOne(Wrappers.<OjProblem>lambdaQuery().eq(OjProblem::getProblemCode, problemCode));
      if (existed == null) {
        OjProblem problem = new OjProblem();
        fillProblem(problem, request, authorId);
        problem.setProblemCode(problemCode);
        problemMapper.insert(problem);
        replaceSamples(problem.getId(), request.samples());
        replaceTestcases(problem.getId(), request.testcases());
        imported.add(getProblem(problem.getId(), admin));
      } else {
        fillProblem(existed, request, existed.getAuthorId() == null ? authorId : existed.getAuthorId());
        existed.setProblemCode(problemCode);
        problemMapper.updateById(existed);
        replaceSamples(existed.getId(), request.samples());
        replaceTestcases(existed.getId(), request.testcases());
        imported.add(getProblem(existed.getId(), admin));
      }
    }
    return imported;
  }

  @Transactional
  public void favorite(Long userId, Long problemId) {
    if (favoriteMapper.selectOne(Wrappers.<OjProblemFavorite>lambdaQuery()
        .eq(OjProblemFavorite::getUserId, userId)
        .eq(OjProblemFavorite::getProblemId, problemId)) != null) {
      return;
    }
    OjProblemFavorite favorite = new OjProblemFavorite();
    favorite.setUserId(userId);
    favorite.setProblemId(problemId);
    favorite.setCreatedAt(LocalDateTime.now());
    favoriteMapper.insert(favorite);
  }

  @Transactional
  public void unfavorite(Long userId, Long problemId) {
    favoriteMapper.delete(Wrappers.<OjProblemFavorite>lambdaQuery()
        .eq(OjProblemFavorite::getUserId, userId)
        .eq(OjProblemFavorite::getProblemId, problemId));
  }

  public List<Long> listFavoriteProblemIds(Long userId) {
    return favoriteMapper.selectList(Wrappers.<OjProblemFavorite>lambdaQuery()
            .eq(OjProblemFavorite::getUserId, userId)
            .orderByDesc(OjProblemFavorite::getCreatedAt))
        .stream()
        .map(OjProblemFavorite::getProblemId)
        .toList();
  }

  public ProblemStatisticsView stats(UserPrincipal principal) {
    List<OjProblem> allProblems = problemMapper.selectList(Wrappers.<OjProblem>lambdaQuery());
    Map<Long, ProblemContext> contextMap = buildProblemContext(allProblems, principal);
    long visibleProblems = allProblems.stream().filter(problem -> Boolean.TRUE.equals(problem.getVisible())).count();
    long hiddenProblems = allProblems.size() - visibleProblems;
    long favoriteCount = contextMap.values().stream().filter(ProblemContext::favorite).count();
    long solvedCount = contextMap.values().stream().filter(ctx -> "SOLVED".equals(ctx.solveStatus())).count();
    long attemptedCount = contextMap.values().stream().filter(ctx -> "ATTEMPTED".equals(ctx.solveStatus())).count();
    long submissionCount = contextMap.values().stream().mapToLong(ProblemContext::userSubmissionCount).sum();
    double acceptanceRate = submissionCount == 0 ? 0.0 : (double) solvedCount / (double) submissionCount;

    List<ProblemStatisticsView.Item> byDifficulty = allProblems.stream()
        .collect(Collectors.groupingBy(OjProblem::getDifficulty, Collectors.counting()))
        .entrySet().stream()
        .map(entry -> new ProblemStatisticsView.Item(entry.getKey(), entry.getValue()))
        .sorted(Comparator.comparing(ProblemStatisticsView.Item::name))
        .toList();

    Map<String, Long> tagCounter = new HashMap<>();
    for (OjProblem problem : allProblems) {
      for (String tag : parseTags(problem.getTagsJson())) {
        tagCounter.merge(tag, 1L, Long::sum);
      }
    }
    List<ProblemStatisticsView.Item> byTag = tagCounter.entrySet().stream()
        .map(entry -> new ProblemStatisticsView.Item(entry.getKey(), entry.getValue()))
        .sorted(Comparator.comparingLong(ProblemStatisticsView.Item::count).reversed())
        .toList();

    return new ProblemStatisticsView(
        allProblems.size(),
        visibleProblems,
        hiddenProblems,
        favoriteCount,
        solvedCount,
        attemptedCount,
        acceptanceRate,
        byDifficulty,
        byTag);
  }

  public RankingView rankings(String range) {
    LocalDateTime from = switch (normalizeRange(range)) {
      case "week" -> LocalDateTime.now().minus(7, ChronoUnit.DAYS);
      case "month" -> LocalDateTime.now().minus(30, ChronoUnit.DAYS);
      default -> null;
    };

    List<SysUser> users = userMapper.selectList(Wrappers.<SysUser>lambdaQuery()
        .eq(SysUser::getStatus, "ACTIVE")
        .orderByAsc(SysUser::getId));
    List<OjSubmission> submissions = submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery()
        .ge(from != null, OjSubmission::getSubmittedAt, from));

    List<RankingView.Entry> entries = new ArrayList<>();
    int rank = 1;
    for (SysUser user : users) {
      List<OjSubmission> userSubmissions = submissions.stream()
          .filter(item -> user.getId().equals(item.getUserId()))
          .toList();
      if (userSubmissions.isEmpty()) {
        continue;
      }
      long solved = userSubmissions.stream()
          .filter(item -> "ACCEPTED".equals(item.getStatus()))
          .map(OjSubmission::getProblemId)
          .distinct()
          .count();
      long attempted = userSubmissions.stream()
          .map(OjSubmission::getProblemId)
          .distinct()
          .count();
      long total = userSubmissions.size();
      double acceptanceRate = total == 0 ? 0.0 : (double) solved / (double) total;
      entries.add(new RankingView.Entry(rank, user.getId(), user.getUsername(), user.getRealName(), solved, attempted, total, acceptanceRate));
    }

    List<RankingView.Entry> sorted = entries.stream()
        .sorted(Comparator
            .comparingLong(RankingView.Entry::acceptedProblems).reversed()
            .thenComparingDouble(RankingView.Entry::acceptanceRate).reversed()
            .thenComparingLong(RankingView.Entry::submissionCount))
        .toList();

    List<RankingView.Entry> ranked = new ArrayList<>();
    int currentRank = 1;
    for (RankingView.Entry entry : sorted) {
      ranked.add(new RankingView.Entry(
          currentRank++,
          entry.userId(),
          entry.username(),
          entry.realName(),
          entry.acceptedProblems(),
          entry.attemptedProblems(),
          entry.submissionCount(),
          entry.acceptanceRate()));
    }
    return new RankingView(normalizeRange(range), ranked);
  }

  private List<ProblemView> buildList(
      List<OjProblem> source,
      UserPrincipal principal,
      String keyword,
      String difficulty,
      String tag,
      String solveStatus,
      Boolean favoritesOnly,
      String sort,
      boolean includeHidden) {
    Map<Long, ProblemContext> contextMap = buildProblemContext(source, principal);

    return source.stream()
        .filter(problem -> matchesKeyword(problem, keyword))
        .filter(problem -> !StringUtils.hasText(difficulty) || difficulty.equalsIgnoreCase(problem.getDifficulty()))
        .filter(problem -> !StringUtils.hasText(tag) || parseTags(problem.getTagsJson()).stream().anyMatch(item -> item.equalsIgnoreCase(tag)))
        .filter(problem -> filterBySolveStatus(contextMap.getOrDefault(problem.getId(), ProblemContext.empty()), solveStatus))
        .filter(problem -> favoritesOnly == null || !favoritesOnly || contextMap.getOrDefault(problem.getId(), ProblemContext.empty()).favorite())
        .sorted(problemComparator(sort, contextMap))
        .map(problem -> toView(problem, includeHidden, contextMap.getOrDefault(problem.getId(), ProblemContext.empty())))
        .toList();
  }

  private Map<Long, ProblemContext> buildProblemContext(List<OjProblem> problems, UserPrincipal principal) {
    Set<Long> problemIds = problems.stream().map(OjProblem::getId).collect(Collectors.toSet());
    Map<Long, ProblemContext> contextMap = new HashMap<>();
    for (Long problemId : problemIds) {
      contextMap.put(problemId, ProblemContext.empty());
    }

    List<OjSubmission> allSubmissions = problemIds.isEmpty()
        ? List.of()
        : submissionMapper.selectList(Wrappers.<OjSubmission>lambdaQuery().in(OjSubmission::getProblemId, problemIds));

    Map<Long, Integer> submissionCount = new HashMap<>();
    Map<Long, Integer> acceptedCount = new HashMap<>();
    for (OjSubmission submission : allSubmissions) {
      submissionCount.merge(submission.getProblemId(), 1, Integer::sum);
      if ("ACCEPTED".equals(submission.getStatus())) {
        acceptedCount.merge(submission.getProblemId(), 1, Integer::sum);
      }
    }
    for (Long problemId : problemIds) {
      ProblemContext base = contextMap.get(problemId);
      contextMap.put(problemId, base.withCounts(submissionCount.getOrDefault(problemId, 0), acceptedCount.getOrDefault(problemId, 0)));
    }

    if (principal == null) {
      return contextMap;
    }

    List<OjSubmission> userSubmissions = allSubmissions.stream()
        .filter(submission -> principal.id().equals(submission.getUserId()))
        .toList();
    Set<Long> favorites = favoriteMapper.selectList(Wrappers.<OjProblemFavorite>lambdaQuery()
            .eq(OjProblemFavorite::getUserId, principal.id())
            .in(!problemIds.isEmpty(), OjProblemFavorite::getProblemId, problemIds))
        .stream()
        .map(OjProblemFavorite::getProblemId)
        .collect(Collectors.toSet());

    Map<Long, List<OjSubmission>> userSubmissionByProblem = userSubmissions.stream()
        .collect(Collectors.groupingBy(OjSubmission::getProblemId));

    for (Long problemId : problemIds) {
      List<OjSubmission> current = userSubmissionByProblem.getOrDefault(problemId, List.of());
      String solve = "UNTOUCHED";
      if (!current.isEmpty()) {
        solve = current.stream().anyMatch(item -> "ACCEPTED".equals(item.getStatus())) ? "SOLVED" : "ATTEMPTED";
      }
      ProblemContext base = contextMap.get(problemId);
      contextMap.put(problemId, base.withUserState(favorites.contains(problemId), solve, current.size()));
    }
    return contextMap;
  }

  private ProblemView toView(OjProblem problem, boolean includeHidden, ProblemContext context) {
    List<String> tags = parseTags(problem.getTagsJson());
    List<OjProblemSample> samples = sampleMapper.selectList(Wrappers.<OjProblemSample>lambdaQuery()
        .eq(OjProblemSample::getProblemId, problem.getId())
        .orderByAsc(OjProblemSample::getSampleOrder));
    List<OjProblemTestcase> testcases = testcaseMapper.selectList(Wrappers.<OjProblemTestcase>lambdaQuery()
        .eq(OjProblemTestcase::getProblemId, problem.getId())
        .orderByAsc(OjProblemTestcase::getCaseOrder));
    if (!includeHidden) {
      testcases = testcases.stream().map(item -> {
        OjProblemTestcase copy = new OjProblemTestcase();
        copy.setCaseOrder(item.getCaseOrder());
        copy.setHidden(item.getHidden());
        copy.setInputText(null);
        copy.setOutputText(null);
        return copy;
      }).toList();
    }
    return ProblemView.from(problem, samples, testcases, tags, includeHidden, context.favorite(), context.solveStatus(), context.submissionCount(), context.acceptedCount());
  }

  private boolean matchesKeyword(OjProblem problem, String keyword) {
    if (!StringUtils.hasText(keyword)) {
      return true;
    }
    String key = keyword.trim().toLowerCase(Locale.ROOT);
    return problem.getTitle().toLowerCase(Locale.ROOT).contains(key)
        || problem.getProblemCode().toLowerCase(Locale.ROOT).contains(key)
        || defaultString(problem.getDescriptionMd(), "").toLowerCase(Locale.ROOT).contains(key)
        || parseTags(problem.getTagsJson()).stream().anyMatch(tag -> tag.toLowerCase(Locale.ROOT).contains(key));
  }

  private boolean filterBySolveStatus(ProblemContext context, String solveStatus) {
    if (!StringUtils.hasText(solveStatus)) {
      return true;
    }
    return solveStatus.trim().equalsIgnoreCase(context.solveStatus());
  }

  private Comparator<OjProblem> problemComparator(String sort, Map<Long, ProblemContext> contextMap) {
    String mode = StringUtils.hasText(sort) ? sort.trim().toUpperCase(Locale.ROOT) : "NEWEST";
    return switch (mode) {
      case "SUBMISSIONS" -> Comparator.comparingInt((OjProblem problem) -> contextMap.getOrDefault(problem.getId(), ProblemContext.empty()).submissionCount()).reversed();
      case "ACCEPTED" -> Comparator.comparingInt((OjProblem problem) -> contextMap.getOrDefault(problem.getId(), ProblemContext.empty()).acceptedCount()).reversed();
      case "DIFFICULTY" -> Comparator.comparingInt((OjProblem problem) -> difficultyRank(problem.getDifficulty())).reversed();
      case "TITLE" -> Comparator.comparing(OjProblem::getTitle, String.CASE_INSENSITIVE_ORDER);
      default -> Comparator.comparing(OjProblem::getCreatedAt).reversed();
    };
  }

  private int difficultyRank(String difficulty) {
    return switch (normalizeDifficulty(difficulty)) {
      case "EPIC" -> 5;
      case "HARD" -> 4;
      case "MEDIUM" -> 3;
      case "EASY" -> 2;
      default -> 1;
    };
  }

  private void fillProblem(OjProblem problem, ProblemCreateRequest request, Long authorId) {
    if (StringUtils.hasText(request.problemCode())) {
      problem.setProblemCode(request.problemCode().trim());
    } else if (!StringUtils.hasText(problem.getProblemCode())) {
      problem.setProblemCode(normalizedCode(request.problemCode(), request.title()));
    }
    problem.setTitle(request.title().trim());
    problem.setSourceType(defaultString(request.sourceType(), "LOCAL"));
    problem.setDifficulty(normalizeDifficulty(defaultString(request.difficulty(), "BEGINNER")));
    problem.setTimeLimitMs(defaultInt(request.timeLimitMs(), 1000, 200, 10000));
    problem.setMemoryLimitMb(defaultInt(request.memoryLimitMb(), 256, 32, 2048));
    problem.setCpuQuota(BigDecimal.ONE);
    problem.setDescriptionMd(defaultString(request.descriptionMd(), ""));
    problem.setInputDesc(defaultString(request.inputDesc(), ""));
    problem.setOutputDesc(defaultString(request.outputDesc(), ""));
    problem.setHintMd(defaultString(request.hintMd(), ""));
    problem.setTagsJson(writeTags(request.tags()));
    problem.setAuthorId(authorId);
    problem.setVisible(request.visible() == null || request.visible());
    if (problem.getCreatedAt() == null) {
      problem.setCreatedAt(LocalDateTime.now());
    }
    problem.setUpdatedAt(LocalDateTime.now());
  }

  private void replaceSamples(Long problemId, List<ProblemCreateRequest.CaseRequest> samples) {
    sampleMapper.delete(Wrappers.<OjProblemSample>lambdaQuery().eq(OjProblemSample::getProblemId, problemId));
    List<ProblemCreateRequest.CaseRequest> data = samples == null ? List.of() : samples;
    for (int i = 0; i < data.size(); i++) {
      ProblemCreateRequest.CaseRequest item = data.get(i);
      OjProblemSample sample = new OjProblemSample();
      sample.setProblemId(problemId);
      sample.setSampleOrder(i + 1);
      sample.setInputText(defaultString(item.input(), ""));
      sample.setOutputText(defaultString(item.output(), ""));
      sampleMapper.insert(sample);
    }
  }

  private void replaceTestcases(Long problemId, List<ProblemCreateRequest.CaseRequest> testcases) {
    testcaseMapper.delete(Wrappers.<OjProblemTestcase>lambdaQuery().eq(OjProblemTestcase::getProblemId, problemId));
    List<ProblemCreateRequest.CaseRequest> data = testcases == null ? List.of() : testcases;
    for (int i = 0; i < data.size(); i++) {
      ProblemCreateRequest.CaseRequest item = data.get(i);
      OjProblemTestcase testcase = new OjProblemTestcase();
      testcase.setProblemId(problemId);
      testcase.setCaseOrder(i + 1);
      testcase.setInputText(defaultString(item.input(), ""));
      testcase.setOutputText(defaultString(item.output(), ""));
      testcase.setHidden(item.hidden() == null || item.hidden());
      testcaseMapper.insert(testcase);
    }
  }

  private List<ProblemCreateRequest> parseImportPayload(String payload) {
    if (!StringUtils.hasText(payload)) {
      return List.of();
    }
    try {
      JsonNode root = objectMapper.readTree(payload);
      JsonNode arrayNode = root.isArray() ? root : root.has("problems") ? root.get("problems") : root.get("data");
      if (arrayNode == null || !arrayNode.isArray()) {
        return List.of();
      }
      List<ProblemCreateRequest> result = new ArrayList<>();
      for (JsonNode node : arrayNode) {
        result.add(parseProblemNode(node));
      }
      return result;
    } catch (Exception error) {
      throw new BusinessException(HttpStatus.BAD_REQUEST, "题库 JSON 格式错误");
    }
  }

  private ProblemCreateRequest parseProblemNode(JsonNode node) {
    List<String> tags = node.has("tags") ? objectMapper.convertValue(node.get("tags"), new TypeReference<List<String>>() {}) : List.of();
    List<ProblemCreateRequest.CaseRequest> samples = parseCases(node, "samples");
    List<ProblemCreateRequest.CaseRequest> testcases = parseCases(node, "testcases");
    if (testcases.isEmpty()) {
      testcases = parseCases(node, "tests");
    }
    if (samples.isEmpty() && !testcases.isEmpty()) {
      samples = testcases.stream().limit(1).toList();
    }
    return new ProblemCreateRequest(
        text(node, "problemCode"),
        text(node, "title"),
        text(node, "sourceType"),
        text(node, "difficulty"),
        intValue(node, "timeLimitMs"),
        intValue(node, "memoryLimitMb"),
        text(node, "descriptionMd", text(node, "description")),
        text(node, "inputDesc", text(node, "input")),
        text(node, "outputDesc", text(node, "output")),
        text(node, "hintMd"),
        boolValue(node, "visible", true),
        tags,
        samples,
        testcases);
  }

  private List<ProblemCreateRequest.CaseRequest> parseCases(JsonNode node, String key) {
    if (!node.has(key) || !node.get(key).isArray()) {
      return List.of();
    }
    List<ProblemCreateRequest.CaseRequest> result = new ArrayList<>();
    for (JsonNode item : node.get(key)) {
      result.add(new ProblemCreateRequest.CaseRequest(
          text(item, "input"),
          text(item, "output"),
          boolValue(item, "hidden", true)));
    }
    return result;
  }

  private String writeTags(List<String> tags) {
    try {
      return objectMapper.writeValueAsString(tags == null ? List.of() : tags.stream().filter(StringUtils::hasText).map(String::trim).toList());
    } catch (Exception error) {
      return "[]";
    }
  }

  private List<String> parseTags(String json) {
    if (!StringUtils.hasText(json)) {
      return List.of();
    }
    try {
      return objectMapper.readValue(json, new TypeReference<List<String>>() {});
    } catch (Exception error) {
      return List.of();
    }
  }

  private String normalizeRange(String range) {
    if (!StringUtils.hasText(range)) {
      return "all";
    }
    String value = range.trim().toLowerCase(Locale.ROOT);
    return switch (value) {
      case "week", "month", "all" -> value;
      default -> "all";
    };
  }

  private static String normalizedCode(String problemCode, String title) {
    if (StringUtils.hasText(problemCode)) {
      return problemCode.trim();
    }
    return "P" + Math.abs(title.hashCode());
  }

  private static String defaultString(String value, String fallback) {
    return StringUtils.hasText(value) ? value.trim() : fallback;
  }

  private static int defaultInt(Integer value, int fallback, int min, int max) {
    int number = value == null ? fallback : value;
    return Math.max(min, Math.min(max, number));
  }

  private static String normalizeDifficulty(String difficulty) {
    String value = StringUtils.hasText(difficulty) ? difficulty.trim().toUpperCase(Locale.ROOT) : "BEGINNER";
    return switch (value) {
      case "BEGINNER", "EASY", "MEDIUM", "HARD", "EPIC" -> value;
      default -> "BEGINNER";
    };
  }

  private static String text(JsonNode node, String key) {
    return node.has(key) && !node.get(key).isNull() ? node.get(key).asText("") : "";
  }

  private static String text(JsonNode node, String key, String fallback) {
    String value = text(node, key);
    return StringUtils.hasText(value) ? value : fallback;
  }

  private static Integer intValue(JsonNode node, String key) {
    return node.has(key) && node.get(key).canConvertToInt() ? node.get(key).asInt() : null;
  }

  private static Boolean boolValue(JsonNode node, String key, boolean fallback) {
    return node.has(key) && !node.get(key).isNull() ? node.get(key).asBoolean(fallback) : fallback;
  }

  private record ProblemContext(
      boolean favorite,
      String solveStatus,
      int submissionCount,
      int acceptedCount,
      int userSubmissionCount) {
    static ProblemContext empty() {
      return new ProblemContext(false, "UNTOUCHED", 0, 0, 0);
    }

    ProblemContext withCounts(int newSubmissionCount, int newAcceptedCount) {
      return new ProblemContext(favorite, solveStatus, newSubmissionCount, newAcceptedCount, userSubmissionCount);
    }

    ProblemContext withUserState(boolean newFavorite, String newSolveStatus, int newUserSubmissionCount) {
      return new ProblemContext(newFavorite, newSolveStatus, submissionCount, acceptedCount, newUserSubmissionCount);
    }
  }
}
