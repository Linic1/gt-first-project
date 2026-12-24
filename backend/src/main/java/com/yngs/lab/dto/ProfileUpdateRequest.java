package com.yngs.lab.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 当前用户修改个人资料请求（不含用户名/角色/状态，防止越权改角色）。 */
public record ProfileUpdateRequest(
        @NotBlank(message = "姓名不能为空") @Size(max = 64, message = "姓名过长") String realName,
        @Size(max = 20, message = "手机号过长") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 128, message = "邮箱过长") String email
) {
}
