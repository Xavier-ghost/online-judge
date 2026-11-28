package com.hustoj.oj.problem.dto;

import com.hustoj.oj.problem.entity.OjContestAnnouncement;
import java.time.LocalDateTime;

public record ContestAnnouncementView(
    Long id,
    Long contestId,
    String title,
    String contentMd,
    Boolean pinned,
    Boolean visible,
    Long publishedBy,
    String publisherName,
    LocalDateTime createdAt) {
  public static ContestAnnouncementView of(OjContestAnnouncement announcement, String publisherName) {
    return new ContestAnnouncementView(
        announcement.getId(),
        announcement.getContestId(),
        announcement.getTitle(),
        announcement.getContentMd(),
        announcement.getPinned(),
        announcement.getVisible(),
        announcement.getPublishedBy(),
        publisherName,
        announcement.getCreatedAt());
  }
}
