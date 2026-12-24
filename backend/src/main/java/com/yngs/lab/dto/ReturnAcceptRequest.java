package com.yngs.lab.dto;

import jakarta.validation.constraints.Size;

/** 归还验收：damaged=true 表示损坏，设备转维修并自动生成维修单。 */
public record ReturnAcceptRequest(
        Boolean damaged,
        @Size(max = 500, message = "验收备注不能超过500字") String remark
) {
    public boolean damagedOrFalse() { return Boolean.TRUE.equals(damaged); }
}
