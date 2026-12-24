package com.yngs.lab.dto;

import jakarta.validation.constraints.NotNull;

/** 维修派单请求。 */
public record RepairAssignRequest(
        @NotNull(message = "维修负责人不能为空") Long assigneeId
) {
}
