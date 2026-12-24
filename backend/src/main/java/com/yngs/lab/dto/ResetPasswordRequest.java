package com.yngs.lab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 管理员重置用户密码请求。 */
public record ResetPasswordRequest(
        @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 64, message = "密码长度需为6-64位") String password
) {
}
