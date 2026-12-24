package com.yngs.lab.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** 续借申请：新的预计归还时间（审批通过后才生效）。 */
public record RenewRequest(
        @NotNull(message = "续借后的预计归还时间不能为空") LocalDateTime expectedReturnAt
) {
}
