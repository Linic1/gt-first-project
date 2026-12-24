package com.yngs.lab.vo;

/** 登录响应：{token, user:{id,username,realName,roleCode,roleName}} */
public record LoginVO(String token, UserInfo user) {
    public record UserInfo(Long id, String username, String realName, String roleCode, String roleName) {
    }
}
