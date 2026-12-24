package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 操作日志视图。 */
public record OperationLogVO(Long id, Long operatorId, String operatorName, String action,
                             String targetType, Long targetId, String detail, String ip,
                             LocalDateTime createdAt) {
}
