package com.yngs.lab.dto;

import jakarta.validation.constraints.Size;

/** 通用原因请求：驳回/取消等（reason 是否必填由业务层按场景校验）。 */
public record ReasonRequest(
        @Size(max = 500, message = "原因不能超过500字") String reason
) {
}
