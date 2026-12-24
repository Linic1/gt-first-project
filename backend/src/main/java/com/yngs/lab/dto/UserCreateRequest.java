package com.yngs.lab.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 创建用户请求。roleId 与 roleCode 二选一（优先 roleId）；密码明文传输后立即 BCrypt 散列存储。 */
public record UserCreateRequest(
        @NotBlank(message = "用户名不能为空") @Size(max = 64, message = "用户名不能超过64字") String username,
        @NotBlank(message = "初始密码不能为空") @Size(min = 6, max = 64, message = "密码长度需为6-64位") String password,
        @Size(max = 64, message = "姓名不能超过64字") String realName,
        @Size(max = 20, message = "手机号不能超过20字") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 128, message = "邮箱不能超过128字") String email,
        Long roleId,
        @Size(max = 32, message = "角色编码不正确") String roleCode
) {
}
