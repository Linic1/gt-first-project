package com.yngs.lab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 报修请求：POST /api/repair */
public record RepairCreateRequest(
        @NotNull(message = "设备ID不能为空") Long equipmentId,
        @NotBlank(message = "故障描述不能为空") @Size(max = 1000, message = "故障描述不能超过1000字") String faultDescription
) {
}
