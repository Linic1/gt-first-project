package com.yngs.lab.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** 编辑用户请求（不含密码，改密码走 reset-password）。status: 1启用 0禁用。 */
public record UserUpdateRequest(
        @Size(max = 64, message = "姓名不能超过64字") String realName,
        @Size(max = 20, message = "手机号不能超过20字") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 128, message = "邮箱不能超过128字") String email,
        Long roleId,
        @Size(max = 32, message = "角色编码不正确") String roleCode,
        Integer status
) {
}
