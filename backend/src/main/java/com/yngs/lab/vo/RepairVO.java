package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 维修/报废记录视图。 */
public record RepairVO(Long id, Long equipmentId, String equipmentCode, String equipmentName,
                       Long labId, String labName, Long reporterId, String reporterName,
                       Long assigneeId, String assigneeName, String faultDescription,
                       String status, String statusLabel, LocalDateTime reportedAt,
                       LocalDateTime finishedAt, String result, LocalDateTime createdAt) {
}
