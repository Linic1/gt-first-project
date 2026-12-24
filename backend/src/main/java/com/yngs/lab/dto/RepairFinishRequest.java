package com.yngs.lab.dto;

import jakarta.validation.constraints.Size;

/** 维修完成请求：result 为维修结果说明。 */
public record RepairFinishRequest(
        @Size(max = 1000, message = "维修结果不能超过1000字") String result
) {
}
