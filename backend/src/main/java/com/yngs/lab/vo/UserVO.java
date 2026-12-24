package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 用户视图（不返回 password_hash）。 */
public record UserVO(Long id, String username, String realName, String phone, String email,
                     Long roleId, String roleCode, String roleName, Integer status,
                     LocalDateTime createdAt) {
}
