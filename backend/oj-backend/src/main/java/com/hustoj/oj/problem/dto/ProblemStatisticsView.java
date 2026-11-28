package com.hustoj.oj.problem.dto;

import java.util.List;

public record ProblemStatisticsView(
    long totalProblems,
    long visibleProblems,
    long hiddenProblems,
    long favoriteCount,
    long solvedCount,
    long attemptedCount,
    double acceptanceRate,
    List<Item> byDifficulty,
    List<Item> byTag) {
  public record Item(String name, long count) {
  }
}
