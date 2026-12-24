package com.yngs.lab.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求（骨架）。密码校验使用 BCrypt 加盐散列比对，不保存明文。
 */
public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空") String password
) {
}
