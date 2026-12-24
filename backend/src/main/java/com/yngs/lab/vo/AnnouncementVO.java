package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 公告视图。 */
public record AnnouncementVO(Long id, String title, String content, Long publisherId, String publisherName,
                             Integer pinned, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
