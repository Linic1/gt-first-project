package com.yngs.lab.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * 借用申请请求（骨架）。
 */
public record BorrowApplyRequest(
        @NotNull(message = "设备ID不能为空") Long equipmentId,
        @NotNull(message = "预计归还时间不能为空") LocalDateTime expectedReturnAt,
        String purpose
) {
}
