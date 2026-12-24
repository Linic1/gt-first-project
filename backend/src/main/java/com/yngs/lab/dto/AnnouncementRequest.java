package com.yngs.lab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 公告发布/编辑请求。pinned: 1置顶 0普通。 */
public record AnnouncementRequest(
        @NotBlank(message = "公告标题不能为空") @Size(max = 200, message = "公告标题不能超过200字") String title,
        @Size(max = 5000, message = "公告内容不能超过5000字") String content,
        Integer pinned
) {
}
