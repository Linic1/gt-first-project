package com.yngs.lab.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 借用申请请求：POST /api/borrow/apply */
public record BorrowApplyRequest(
        @NotNull(message = "设备ID不能为空") Long equipmentId,
        @NotNull(message = "预计归还时间不能为空") LocalDateTime expectedReturnAt,
        @Size(max = 500, message = "借用用途不能超过500字") String purpose
) {
}
